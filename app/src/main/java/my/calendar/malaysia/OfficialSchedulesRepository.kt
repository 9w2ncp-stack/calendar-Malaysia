package my.calendar.malaysia

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class PensionPayment(val month: String, val date: String, val day: String)

data class OfficialScheduleStatus(
    val pensionPayments: List<PensionPayment>,
    val pensionUpdatedAt: Long,
    val taxPublished: Boolean,
    val taxCheckedAt: Long
)

object OfficialSchedulesRepository {
    private const val PREFS = "official_schedules"
    private const val KWAP_URL = "https://www.kwap.gov.my/pension-services/jadual-pembayaran-pencen"
    private const val HASIL_URL = "https://www.hasil.gov.my/borang/program-memfail-borang-nyata/"

    fun cached(context: Context, year: Int = java.time.Year.now().value): OfficialScheduleStatus {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val rows = runCatching {
            val array = JSONArray(prefs.getString("pension_$year", "[]"))
            (0 until array.length()).mapNotNull { i ->
                array.optJSONObject(i)?.let {
                    PensionPayment(it.optString("month"), it.optString("date"), it.optString("day"))
                }
            }
        }.getOrDefault(emptyList())
        return OfficialScheduleStatus(rows, prefs.getLong("pension_updated_$year", 0L),
            prefs.getBoolean("tax_${year}_published", false), prefs.getLong("tax_checked_$year", 0L))
    }

    suspend fun refresh(context: Context, year: Int = java.time.Year.now().value): OfficialScheduleStatus = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        var pensionRows = cached(context, year).pensionPayments
        var pensionUpdated = cached(context, year).pensionUpdatedAt
        var taxPublished = cached(context, year).taxPublished
        var taxChecked = cached(context, year).taxCheckedAt

        try {
            val html = fetch(KWAP_URL)
            val rows = parsePensionRows(html, year)
            if (rows.size == 12) {
                val array = JSONArray()
                rows.forEach { array.put(JSONObject().put("month", it.month).put("date", it.date).put("day", it.day)) }
                pensionRows = rows
                pensionUpdated = System.currentTimeMillis()
                prefs.edit().putString("pension_$year", array.toString())
                    .putLong("pension_updated_$year", pensionUpdated).apply()
            }
        } catch (_: Exception) { }

        try {
            val html = fetch(HASIL_URL)
            val plain = html.replace(Regex("<[^>]+>"), " ")
                .replace("&nbsp;", " ").replace("&amp;", "&")
                .replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)
            taxPublished = plain.contains("program memfail borang nyata (bn) bagi tahun $year") &&
                !plain.contains("program memfail borang nyata (bn) bagi tahun $year akan datang")
            taxChecked = System.currentTimeMillis()
            prefs.edit().putBoolean("tax_${year}_published", taxPublished)
                .putLong("tax_checked_$year", taxChecked).apply()
        } catch (_: Exception) { }

        OfficialScheduleStatus(pensionRows, pensionUpdated, taxPublished, taxChecked)
    }

    private fun fetch(address: String): String {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12000
            readTimeout = 12000
            setRequestProperty("User-Agent", "KalendarMalaysia/1.0 (official schedule refresh)")
            setRequestProperty("Accept", "text/html,application/xhtml+xml")
        }
        return try {
            if (connection.responseCode !in 200..299) error("HTTP ${connection.responseCode}")
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally { connection.disconnect() }
    }

    private fun parsePensionRows(html: String, year: Int): List<PensionPayment> {
        val monthNames = listOf("JANUARI","FEBRUARI","MAC","APRIL","MEI","JUN","JULAI","OGOS","SEPTEMBER","OKTOBER","NOVEMBER","DISEMBER")
        val rows = Regex("(?is)<tr[^>]*>(.*?)</tr>").findAll(html).mapNotNull { match ->
            val cells = Regex("(?is)<t[dh][^>]*>(.*?)</t[dh]>").findAll(match.groupValues[1])
                .map { it.groupValues[1].replace(Regex("<[^>]+>"), " ").replace("&nbsp;", " ").trim().uppercase(Locale.ROOT) }
                .toList()
            if (cells.size < 3) return@mapNotNull null
            val month = cells.firstOrNull { value -> monthNames.any { value.contains(it) } } ?: return@mapNotNull null
            val date = cells.firstOrNull { Regex("\\d{2}\\.\\d{2}\\.$year").containsMatchIn(it) } ?: return@mapNotNull null
            val day = cells.getOrNull(cells.indexOf(date) + 1).orEmpty()
            PensionPayment(monthNames.first { month.contains(it) }.lowercase(Locale("ms","MY"))
                .replaceFirstChar { it.titlecase(Locale("ms","MY")) }, date, day)
        }.toList()
        val unique = rows.distinctBy { it.date }
        if (unique.size != 12) return emptyList()
        val parsed = unique.mapNotNull { row ->
            val match = Regex("(\\d{2})\\.(\\d{2})\\.$year").find(row.date) ?: return@mapNotNull null
            val day = match.groupValues[1].toIntOrNull() ?: return@mapNotNull null
            val month = match.groupValues[2].toIntOrNull() ?: return@mapNotNull null
            runCatching { java.time.LocalDate.of(year, month, day) }.getOrNull()?.let { row }
        }
        val months = parsed.mapNotNull { row ->
            Regex("\\d{2}\\.(\\d{2})\\.$year").find(row.date)?.groupValues?.get(1)?.toIntOrNull()
        }.toSet()
        if (parsed.size != 12 || months != (1..12).toSet()) return emptyList()
        return parsed
    }
}
