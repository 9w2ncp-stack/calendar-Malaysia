package my.calendar.malaysia

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.YearMonth

data class PrayerDay(
    val date: String,
    val hijri: String,
    val imsak: String,
    val fajr: String,
    val syuruk: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String
)

object PrayerTimesRepository {
    private const val PREFS = "calendar_prayer"
    private fun cacheKey(zone: String, month: YearMonth) = "prayer_${zone}_${month}"

    fun cached(context: Context, zone: String, month: YearMonth): List<PrayerDay> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(cacheKey(zone, month), null) ?: return emptyList()
        return try { parse(JSONArray(raw)) } catch (_: Exception) { emptyList() }
    }

    suspend fun refresh(context: Context, zone: String, month: YearMonth): List<PrayerDay> =
        withContext(Dispatchers.IO) {
            // Never let a stale or malformed saved zone crash the startup coroutine.
            if (!zone.matches(Regex("[A-Z]{3}0[1-9]"))) return@withContext emptyList()
            val url = URL("https://www.e-solat.gov.my/index.php?r=esolatApi/takwimsolat&zone=$zone&period=year")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10000
                readTimeout = 10000
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (connection.responseCode !in 200..299) return@withContext cached(context, zone, month)
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(body)
                val rows = root.optJSONArray("prayerTime") ?: root.optJSONArray("data")
                    ?: return@withContext cached(context, zone, month)
                val result = parse(rows)
                if (result.isNotEmpty()) {
                    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                        .putString(cacheKey(zone, month), rows.toString())
                        .putLong("updated_${zone}_${month}", System.currentTimeMillis()).apply()
                    result
                } else cached(context, zone, month)
            } catch (_: Exception) {
                cached(context, zone, month)
            } finally { connection.disconnect() }
        }

    private fun parse(rows: JSONArray): List<PrayerDay> = (0 until rows.length()).mapNotNull { i ->
        val row = rows.optJSONObject(i) ?: return@mapNotNull null
        val date = row.optString("date")
        if (date.isBlank()) return@mapNotNull null
        PrayerDay(
            date = date,
            hijri = row.optString("hijri"),
            imsak = row.optString("imsak"),
            fajr = row.optString("fajr"),
            syuruk = row.optString("syuruk"),
            dhuhr = row.optString("dhuhr"),
            asr = row.optString("asr"),
            maghrib = row.optString("maghrib"),
            isha = row.optString("isha")
        )
    }

    fun today(rows: List<PrayerDay>, date: LocalDate): PrayerDay? {
        val iso = date.toString()
        return rows.firstOrNull { it.date == iso || it.date.equals(date.format(java.time.format.DateTimeFormatter.ofPattern("dd-MMM-yyyy")), ignoreCase = true) }
    }
}
