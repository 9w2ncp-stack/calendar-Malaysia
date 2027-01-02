package my.calendar.malaysia

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.ImageView
import android.graphics.Matrix
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val Ink = Color(0xFF102A43)
private val Teal = Color(0xFFB21F2D)
private val GroupAColor = Color(0xFFFFE6A6)
private val GroupBColor = Color(0xFFDCE8F7)
private val WeekendColor = Color(0xFFFFE4E6)
private val FridayWeekendColor = Color(0xFFE0EDFF)
private val Canvas = Color(0xFFF5F7FA)
private val MalaysiaSurface = Color(0xFFFFFCF5)
private val Muted = Color(0xFF687887)
private val MalaysiaBlue = Color(0xFF073B78)
private val MalaysiaGold = Color(0xFFFFC928)

private data class MalaysiaThemeOption(val id: String, val name: String, val accent: Color, val blue: Color, val surface: Color, val canvas: Color, val gold: Color)
private val malaysiaThemes = listOf(
    MalaysiaThemeOption("jalur", "Jalur Gemilang", Color(0xFFB21F2D), Color(0xFF073B78), Color(0xFFFFFCF5), Color(0xFFF5F7FA), Color(0xFFFFC928)),
    MalaysiaThemeOption("songket", "Songket Diraja", Color(0xFF8A6425), Color(0xFF173B35), Color(0xFFFFF8E8), Color(0xFFF2EBDD), Color(0xFFD9B45B)),
    MalaysiaThemeOption("bunga", "Bunga Raya", Color(0xFFB21F55), Color(0xFF173B68), Color(0xFFFFF7FA), Color(0xFFF7EEF2), Color(0xFFFFC857)),
    MalaysiaThemeOption("tropika", "Tropika Malaysia", Color(0xFF087F6B), Color(0xFF075985), Color(0xFFF2FCF8), Color(0xFFEAF4F1), Color(0xFFFFC928)),
    MalaysiaThemeOption("malam", "Malam Merdeka", Color(0xFFFFC928), Color(0xFF102A43), Color(0xFF18344F), Color(0xFF10243A), Color(0xFFFFC928)),
    MalaysiaThemeOption("minimal", "Putih Premium", Color(0xFF245A9B), Color(0xFF173B68), Color(0xFFFFFFFF), Color(0xFFF4F6F8), Color(0xFFD6A72C)),
    MalaysiaThemeOption("batik", "Batik Nusantara", Color(0xFFB45309), Color(0xFF164E63), Color(0xFFFFF7ED), Color(0xFFF5EDE2), Color(0xFF0F766E)),
    MalaysiaThemeOption("merdeka", "Merdeka Gemilang", Color(0xFFDC2626), Color(0xFF123B78), Color(0xFFFFF8F1), Color(0xFFF1F5FC), Color(0xFFFBBF24)),
    MalaysiaThemeOption("zamrud", "Zamrud Diraja", Color(0xFF047857), Color(0xFF064E3B), Color(0xFFF2FBF5), Color(0xFFE7F3EC), Color(0xFFD6B45A))
    ,MalaysiaThemeOption("harimau", "Harimau Malaya", Color(0xFFD97706), Color(0xFF172B3A), Color(0xFFFFF8ED), Color(0xFFF3E9D9), Color(0xFFFFC928))
)
private fun ui(ms: String, en: String, english: Boolean): String = if (english) en else ms
private fun prayerAreaName(zone: String): String = when (zone.uppercase()) {
    "SGR01", "SGR02", "SGR03", "SGR05", "SGR03", "SGR02", "SGR04", "SGR01", "SGR06", "SGR07", "SGR08", "SGR09" -> when (zone.uppercase()) {
        "SGR05" -> "Sepang, Selangor"
        "SGR03" -> "Petaling, Selangor"
        "SGR02" -> "Gombak, Selangor"
        "SGR04" -> "Hulu Langat, Selangor"
        "SGR01" -> "Hulu Selangor, Selangor"
        "SGR06" -> "Sabak Bernam, Selangor"
        "SGR07" -> "Kuala Selangor"
        "SGR08" -> "Klang, Selangor"
        "SGR09" -> "Kuala Langat, Selangor"
        else -> "Selangor"
    }
    "WLY01" -> "Kuala Lumpur / Putrajaya"
    "PRK01", "PRK02" -> "Perak"
    "PNG01" -> "Pulau Pinang"
    "JHR01", "JHR02" -> "Johor"
    "MLK01" -> "Melaka"
    "PHG01" -> "Pahang"
    "SBH01" -> "Sabah"
    "SWK01" -> "Sarawak"
    else -> "Zon $zone"
}

private fun holidayTitle(name: String, english: Boolean): String = if (!english) name else when (name) {
    "Tahun Baharu" -> "New Year’s Day"
    "Tahun Baharu Cina" -> "Chinese New Year"
    "Tahun Baharu Cina (Hari Kedua)" -> "Chinese New Year (Second Day)"
    "Hari Raya Aidilfitri" -> "Eid al-Fitr"
    "Hari Raya Aidilfitri (Hari Kedua)" -> "Eid al-Fitr (Second Day)"
    "Hari Pekerja" -> "Labour Day"
    "Hari Raya Aidiladha" -> "Eid al-Adha"
    "Hari Wesak" -> "Wesak Day"
    "Awal Muharam" -> "Islamic New Year"
    "Hari Keputeraan Yang di-Pertuan Agong" -> "King’s Birthday"
    "Maulidur Rasul" -> "Prophet Muhammad’s Birthday"
    "Hari Kebangsaan" -> "National Day"
    "Hari Malaysia" -> "Malaysia Day"
    "Deepavali" -> "Deepavali"
    "Hari Krismas" -> "Christmas Day"
    else -> name
}

private fun celebrationIcon(name: String): String = when {
    "Cina" in name -> "🧧"
    "Aidilfitri" in name -> "🌙"
    "Aidiladha" in name -> "🐑"
    "Wesak" in name -> "🪷"
    "Deepavali" in name -> "🪔"
    "Krismas" in name -> "🎄"
    "Kebangsaan" in name || "Malaysia" in name -> "🇲🇾"
    "Pekerja" in name -> "👷"
    "Muharam" in name || "Maulidur" in name -> "🕌"
    "Tahun Baharu" in name -> "🎉"
    else -> "🎊"
}

private val states = listOf("Semua Negeri","Johor","Kedah","Kelantan","Melaka","Negeri Sembilan","Pahang","Perak","Perlis","Pulau Pinang","Sabah","Sarawak","Selangor","Terengganu","W.P. Kuala Lumpur","W.P. Labuan","W.P. Putrajaya")

private fun hasFridayWeekend(state: String): Boolean = state in setOf("Kedah", "Kelantan", "Terengganu")

data class CalendarEvent(val id: Long, val date: String, val title: String, val note: String, val time: String = "09:00", val category: String = "other", val birthDate: String = "", val attachments: List<String> = emptyList())

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashDiagnostics.install(applicationContext)
        val previousCrash = CrashDiagnostics.read(applicationContext)
        if (previousCrash != null) {
            setContent { CrashDiagnosticsScreen(previousCrash) { CrashDiagnostics.clear(applicationContext); recreate() } }
        } else {
            setContent { KalendarMalaysiaApp(this) }
        }
    }

    override fun onStop() {
        // Save a final local JSON snapshot whenever the app leaves the foreground.
        // Android may skip lifecycle callbacks during force-stop or process termination;
        // state-change backups remain the fallback for those cases.
        runCatching { writeAutomaticBackup(applicationContext) }
        super.onStop()
    }
}

@Composable
private fun CrashDiagnosticsScreen(report: String, onClear: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Column(
        modifier = Modifier.fillMaxSize().background(Canvas).verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Laporan ralat Kalendar Malaysia", color = MalaysiaBlue, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Text("Aplikasi mengesan ia tertutup secara tidak dijangka pada sesi sebelumnya. Salin laporan ini dan hantarkan untuk mengenal pasti puncanya.", color = Ink)
        Button(onClick = {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Kalendar Malaysia crash report", report))
        }, modifier = Modifier.fillMaxWidth()) { Text("Salin laporan ralat") }
        OutlinedButton(onClick = onClear, modifier = Modifier.fillMaxWidth()) { Text("Padam laporan dan cuba buka aplikasi") }
        Text(report, color = Ink, fontSize = 11.sp)
    }
}

private fun writeAutomaticBackup(context: Context) {
    val root = JSONObject().put("format","kalendar-malaysia-backup").put("version",2).put("createdAt",System.currentTimeMillis()).put("automatic",true)
    val stores = JSONObject()
    listOf("calendar","calendar_prayer","calendar_reminder_settings").forEach { name ->
        val values = JSONObject()
        context.getSharedPreferences(name,Context.MODE_PRIVATE).all.forEach { (key,value) ->
            val item = when(value) {
                is String -> JSONObject().put("type","s").put("value",value)
                is Boolean -> JSONObject().put("type","b").put("value",value)
                is Int -> JSONObject().put("type","i").put("value",value)
                is Long -> JSONObject().put("type","l").put("value",value)
                is Float -> JSONObject().put("type","f").put("value",value.toDouble())
                is Set<*> -> JSONObject().put("type","ss").put("value",JSONArray(value.map { it.toString() }))
                else -> error("Unsupported preference type: $key")
            }
            values.put(key,item)
        }
        stores.put(name,values)
    }
    root.put("preferences",stores)
    context.openFileOutput("kalendar-malaysia-auto-backup.json",Context.MODE_PRIVATE).bufferedWriter().use { it.write(root.toString(2)) }
}

private fun loadEvents(context: Context): List<CalendarEvent> {
    val raw = context.getSharedPreferences("calendar", Context.MODE_PRIVATE).getString("events", "[]") ?: "[]"
    return runCatching {
        val a = JSONArray(raw)
        (0 until a.length()).mapNotNull { index ->
            runCatching {
                val o = a.optJSONObject(index) ?: return@runCatching null
                val id = o.optLong("id", 0L)
                val date = o.optString("date")
                val title = o.optString("title").trim()
                val time = o.optString("time", "09:00")
                if (id == 0L || title.isBlank() || runCatching { LocalDate.parse(date) }.isFailure ||
                    !time.matches(Regex("[0-2][0-9]:[0-5][0-9]")) || time.substring(0,2).toInt() >= 24) return@runCatching null
                CalendarEvent(id,date,title,o.optString("note"),time,o.optString("category","other"),o.optString("birthDate",""),(o.optJSONArray("attachments") ?: JSONArray()).let { a -> (0 until a.length()).mapNotNull { a.optString(it).takeIf(String::isNotBlank) } })
            }.getOrNull()
        }.filterNot { it.title.contains(Regex("""\$\{[^}]+\}""")) }
            .distinctBy { it.id }
    }.getOrDefault(emptyList())
}
private fun saveEvents(context: Context, events: List<CalendarEvent>) {
    val a = JSONArray()
    events.forEach { e -> a.put(JSONObject().put("id",e.id).put("date",e.date).put("title",e.title).put("note",e.note).put("time",e.time).put("category",e.category).put("birthDate",e.birthDate).put("attachments",JSONArray(e.attachments))) }
    context.getSharedPreferences("calendar", Context.MODE_PRIVATE).edit().putString("events",a.toString()).apply()
}
private fun loadHolidayData(context: Context, year: Int): JSONObject? = try {
    val prefs = context.getSharedPreferences("calendar", Context.MODE_PRIVATE)
    prefs.getString("calendar_data_$year", null)?.let { JSONObject(it) }
        ?: context.assets.open("calendar_$year.json").bufferedReader().use { JSONObject(it.readText()) }
} catch (_: Exception) { null }

private suspend fun refreshHolidayData(context: Context, year: Int): JSONObject? = withContext(Dispatchers.IO) {
    try {
        val url = URL("https://raw.githubusercontent.com/9w2ncp-stack/calendar-Malaysia/main/app/src/main/assets/calendar_$year.json")
        val connection = (url.openConnection() as HttpURLConnection).apply { connectTimeout = 7000; readTimeout = 7000 }
        try {
            if (connection.responseCode !in 200..299) return@withContext null
            val json = connection.inputStream.bufferedReader().use { it.readText() }
            val parsed = JSONObject(json)
            if (parsed.optInt("year") != year) return@withContext null
            val holidays = parsed.optJSONArray("holidays") ?: JSONArray()
            for (i in 0 until holidays.length()) {
                val date = holidays.optJSONObject(i)?.optString("date").orEmpty()
                if (!runCatching { LocalDate.parse(date).year == year }.getOrDefault(false)) return@withContext null
            }
            context.getSharedPreferences("calendar", Context.MODE_PRIVATE).edit().putString("calendar_data_$year", json).putLong("calendar_updated_$year", System.currentTimeMillis()).apply()
            parsed
        } finally { connection.disconnect() }
    } catch (_: Exception) { null }
}



private fun loadSalaryData(context: Context, year: Int): JSONObject? = try {
    val prefs = context.getSharedPreferences("calendar", Context.MODE_PRIVATE)
    val cached = prefs.getString("salary_data_$year", null)
        ?: if (year == 2027) prefs.getString("salary_data", null) else null
    if (cached != null) JSONObject(cached)
    else context.assets.open("salary_$year.json").bufferedReader().use { JSONObject(it.readText()) }
} catch (_: Exception) { null }

private suspend fun refreshSalaryData(context: Context, year: Int): JSONObject? = withContext(Dispatchers.IO) {
    try {
        val url = URL("https://raw.githubusercontent.com/9w2ncp-stack/calendar-Malaysia/main/app/src/main/assets/salary_$year.json")
        val connection = (url.openConnection() as HttpURLConnection).apply { connectTimeout = 10000; readTimeout = 10000 }
        try {
            if (connection.responseCode !in 200..299) return@withContext null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val parsed = JSONObject(body)
            val payments = parsed.optJSONArray("payments")
            if (parsed.optInt("year") != year || payments == null || payments.length() != 12) return@withContext null
            val paymentMonths = mutableSetOf<Int>()
            for (i in 0 until payments.length()) {
                val date = payments.optJSONObject(i)?.optString("date").orEmpty()
                val parsedDate = runCatching { LocalDate.parse(date) }.getOrNull() ?: return@withContext null
                if (parsedDate.year != year || !paymentMonths.add(parsedDate.monthValue)) return@withContext null
            }
            if (paymentMonths != (1..12).toSet()) return@withContext null
            context.getSharedPreferences("calendar", Context.MODE_PRIVATE).edit()
                .putString("salary_data_$year", body)
                .putString("salary_data", body)
                .putLong("salary_updated_$year", System.currentTimeMillis()).apply()
            parsed
        } finally { connection.disconnect() }
    } catch (_: Exception) { null }
}

private fun hijriLabel(date: LocalDate, english:Boolean = false): String = try {
    val h = HijrahDate.from(date)
    val months = if(english) listOf("", "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani", "Jumada al-Awwal", "Jumada al-Thani", "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qadah", "Dhu al-Hijjah") else listOf("", "Muharam", "Safar", "Rabiulawal", "Rabiulakhir", "Jamadilawal", "Jamadilakhir", "Rejab", "Syaaban", "Ramadan", "Syawal", "Zulkaedah", "Zulhijjah")
    "${h.get(ChronoField.DAY_OF_MONTH)} ${months[h.get(ChronoField.MONTH_OF_YEAR)]} ${h.get(ChronoField.YEAR)}H"
} catch (_: Exception) { if(english) "Hijri date unavailable" else "Tarikh Hijri tidak tersedia" }

private fun settingEnglish(key:String):Pair<String,String> = when(key) {
    "Kalendar & Cuti" -> "Calendar & Holidays" to "State selection, public holidays and school holidays."
    "Penyegerakan Kalendar" -> "Calendar Sync" to "Google Calendar, phone calendar and MYMEDIVIA."
    "Peringatan & Notifikasi" -> "Reminders & Notifications" to "Event and reminder notification settings."
    "Waktu Solat" -> "Prayer Times" to "GPS zone, area selection and JAKIM timetable."
    "Gaji & Kewangan" -> "Payday & Finance" to "JANM salary, KWAP pension and custom payday."
    "Tema & Bahasa" -> "Theme & Language" to "Bahasa Melayu, English and visual themes."
    "Privasi & Offline" -> "Privacy & Offline" to "Personal data stays on your phone; core features work offline."
    "Maklumat Aplikasi" -> "App Information" to "Version and developer information."
    else -> "Backup & Restore" to "Export and restore app data without Google Drive."
}
private fun hijriDayLabel(date: LocalDate): String = try { HijrahDate.from(date).get(ChronoField.DAY_OF_MONTH).toString() } catch (_: Exception) { "" }

private fun islamicOccasion(date: LocalDate): String? = try {
    val h = HijrahDate.from(date)
    val day = h.get(ChronoField.DAY_OF_MONTH)
    val month = h.get(ChronoField.MONTH_OF_YEAR)
    when {
        month == 1 && day == 1 -> "Awal Muharam (anggaran)"
        month == 3 && day == 12 -> "Maulidur Rasul (anggaran)"
        month == 9 && day == 1 -> "Awal Ramadan (anggaran)"
        month == 9 && day == 17 -> "Nuzul al-Quran (anggaran)"
        month == 10 && day == 1 -> "Aidilfitri (anggaran)"
        month == 12 && day == 10 -> "Aidiladha (anggaran)"
        else -> null
    }
} catch (_: Exception) { null }

@Composable
private fun KalendarMalaysiaApp(context: Context) {
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selected by remember { mutableStateOf(LocalDate.now()) }
    var tab by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf((context.getSharedPreferences("calendar",0).getString("state","Semua Negeri") ?: "Semua Negeri").let { if (it == "Persekutuan") "Semua Negeri" else it }) }
    var events by remember { mutableStateOf(loadEvents(context)) }
    var calendarSyncStatus by remember { mutableStateOf("Belum disegerakkan") }
    var deviceCalendars by remember { mutableStateOf(emptyList<DeviceCalendar>()) }
    var selectedDeviceCalendarId by remember { mutableLongStateOf(context.getSharedPreferences("calendar",0).getLong("device_calendar_id",-1L)) }
    val calendarPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants[Manifest.permission.READ_CALENDAR] == true && grants[Manifest.permission.WRITE_CALENDAR] == true) {
            deviceCalendars = DeviceCalendarSync.calendars(context)
            if (deviceCalendars.isNotEmpty()) {
                if (deviceCalendars.none { it.id == selectedDeviceCalendarId }) selectedDeviceCalendarId = deviceCalendars.first().id
                calendarSyncStatus = "Kebenaran diberi. Pilih kalendar dan tekan Sync sekarang."
            } else calendarSyncStatus = "Tiada kalendar telefon yang boleh ditulis."
        } else calendarSyncStatus = "Kebenaran kalendar diperlukan untuk sync dua hala."
    }
    var showAdd by remember { mutableStateOf(false) }
    var eventFormError by remember { mutableStateOf("") }
    var editingEventId by remember { mutableStateOf<Long?>(null) }
    var eventAttachments by remember { mutableStateOf<List<String>>(emptyList()) }
    val attachmentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val accepted = uris.filter { uri ->
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }.isSuccess || true
        }.map { it.toString() }
        eventAttachments = (eventAttachments + accepted).distinct()
    }
     var eventSection by remember { mutableIntStateOf(0) }
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var eventTime by remember { mutableStateOf("09:00") }
    var eventCategory by remember { mutableStateOf("other") }
    var weddingVenue by remember { mutableStateOf("") }
    var pendingWeddingAnniversary by remember { mutableStateOf<CalendarEvent?>(null) }
    var birthDate by remember { mutableStateOf("") }
    val reminderPrefs = remember { context.getSharedPreferences("calendar_reminder_settings", Context.MODE_PRIVATE) }
    var remindersEnabled by remember { mutableStateOf(reminderPrefs.getBoolean("enabled", true)) }
    var reminderSoundEnabled by remember { mutableStateOf(reminderPrefs.getBoolean("sound", true)) }
    var reminderVibrationEnabled by remember { mutableStateOf(reminderPrefs.getBoolean("vibration", true)) }
    var celebrationMessagesEnabled by remember { mutableStateOf(reminderPrefs.getBoolean("celebrations", true)) }
    var reminderTestStatus by remember { mutableStateOf("") }
    var reminderDiagnosticsRefresh by remember { mutableIntStateOf(0) }
    var reminderPermissionGranted by remember { mutableStateOf(android.os.Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) }
    val reminderPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> reminderPermissionGranted = granted }
    var showStates by remember { mutableStateOf(false) }
    var eventDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var english by remember { mutableStateOf(context.getSharedPreferences("calendar",0).getBoolean("english",false)) }
    var themeId by remember { mutableStateOf(context.getSharedPreferences("calendar",0).getString("theme_id","jalur") ?: "jalur") }
    val activeTheme = malaysiaThemes.firstOrNull { it.id == themeId } ?: malaysiaThemes.first()
    var prayerZone by remember { mutableStateOf((context.getSharedPreferences("calendar_prayer",0).getString("zone","SGR01") ?: "SGR01").let { if (it == "SGR-SPG") "SGR05" else it }) }
    var prayerRows by remember { mutableStateOf(PrayerTimesRepository.cached(context, prayerZone, YearMonth.now())) }
    var salaryDay by remember { mutableStateOf(context.getSharedPreferences("calendar",0).getInt("private_salary_day",25).toString()) }
    var salaryData by remember { mutableStateOf(loadSalaryData(context, YearMonth.now().year)) }
    var officialSchedules by remember { mutableStateOf(OfficialSchedulesRepository.cached(context)) }
    var expandedSettingsSection by remember { mutableStateOf("Kalendar & Cuti") }
    var backupStatus by remember { mutableStateOf("Backup belum dibuat.") }
    var showResetWarning by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var resetPhrase by remember { mutableStateOf("") }
    var autoBackupStatus by remember { mutableStateOf("Backup automatik akan dikemas kini apabila data atau tetapan berubah.") }
    var snapshotAvailable by remember { mutableStateOf(context.getFileStreamPath("kalendar-malaysia-pre-restore.json").exists()) }
    val exportSnapshot = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            require(context.getFileStreamPath("kalendar-malaysia-pre-restore.json").exists()) { "Snapshot belum tersedia." }
            val raw = context.openFileInput("kalendar-malaysia-pre-restore.json").bufferedReader().use { it.readText() }
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(raw) } ?: error("Gagal menulis fail snapshot.")
        }.onSuccess { backupStatus = "Snapshot pra-restore berjaya dieksport." }
            .onFailure { backupStatus = "Eksport snapshot gagal: ${it.message}" }
    }
    val exportBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            val root = JSONObject().put("format","kalendar-malaysia-backup").put("version",2)
                .put("createdAt",System.currentTimeMillis())
            val stores = JSONObject()
            listOf("calendar","calendar_prayer","calendar_reminder_settings").forEach { name ->
                val values = JSONObject()
                context.getSharedPreferences(name,Context.MODE_PRIVATE).all.forEach { (key,value) ->
                    val item = when(value) {
                        is String -> JSONObject().put("type","s").put("value",value)
                        is Boolean -> JSONObject().put("type","b").put("value",value)
                        is Int -> JSONObject().put("type","i").put("value",value)
                        is Long -> JSONObject().put("type","l").put("value",value)
                        is Float -> JSONObject().put("type","f").put("value",value.toDouble())
                        is Set<*> -> JSONObject().put("type","ss").put("value",JSONArray(value.map { it as? String ?: error("Nilai set tidak sah: $key") }))
                        else -> error("Jenis data tidak disokong untuk kunci $key")
                    }
                    values.put(key,item)
                }
                stores.put(name,values)
            }
            root.put("preferences",stores)
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(root.toString(2)) }
                ?: error("Gagal menulis fail.")
        }.onSuccess { backupStatus="Backup berjaya disimpan (JSON offline)." }
            .onFailure { backupStatus="Backup gagal: ${it.message}" }
    }
    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) runCatching {
            val raw=context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("Fail tidak boleh dibaca.")
            val root=JSONObject(raw)
            require(root.optString("format")=="kalendar-malaysia-backup" && root.optInt("version") in 1..2) { "Format atau versi backup tidak sah." }
            val stores=root.getJSONObject("preferences")
            val names=listOf("calendar","calendar_prayer","calendar_reminder_settings")
            val validated=linkedMapOf<String,MutableMap<String,Any>>()
            names.forEach { name ->
                val values=stores.optJSONObject(name) ?: error("Data $name tiada dalam backup.")
                val parsed=linkedMapOf<String,Any>()
                val keys=values.keys()
                while(keys.hasNext()) {
                    val key=keys.next()
                    val item=values.getJSONObject(key)
                    val value:Any=when(item.optString("type")) {
                        "s" -> item.getString("value")
                        "b" -> item.getBoolean("value")
                        "i" -> item.getInt("value")
                        "l" -> item.getLong("value")
                        "f" -> item.getDouble("value").toFloat()
                        "ss" -> {
                            val array=item.getJSONArray("value")
                            (0 until array.length()).map { array.getString(it) }.toSet()
                        }
                        else -> error("Jenis data tidak disokong: $name/$key")
                    }
                    parsed[key]=value
                }
                validated[name]=parsed
            }
            val restoredEvents=validated["calendar"]?.get("events") as? String ?: "[]"
            val parsedEvents=JSONArray(restoredEvents)
            val eventList=(0 until parsedEvents.length()).map { index ->
                val item=parsedEvents.getJSONObject(index)
                val attachmentArray=item.optJSONArray("attachments") ?: JSONArray()
                CalendarEvent(item.getLong("id"),item.getString("date"),item.getString("title"),item.optString("note"),item.optString("time","09:00"),item.optString("category","other"),item.optString("birthDate",""),(0 until attachmentArray.length()).mapNotNull { attachmentArray.optString(it).takeIf(String::isNotBlank) })
            }
            require(eventList.all { it.id>0 && runCatching { LocalDate.parse(it.date) }.isSuccess && it.title.isNotBlank() && !it.title.contains(Regex("""\$\{[^}]+\}""")) && it.time.matches(Regex("[0-2][0-9]:[0-5][0-9]")) && it.time.substring(0,2).toInt()<24 }) { "Rekod acara dalam backup tidak sah." }
            require(eventList.map { it.id }.distinct().size==eventList.size) { "Backup mengandungi ID acara pendua." }

            val previousEvents = loadEvents(context)
            val previousEventIds = previousEvents.map { it.id }.toSet()
            val snapshots=names.associateWith { name -> context.getSharedPreferences(name,Context.MODE_PRIVATE).all.mapValues { (_,value) -> value ?: error("Nilai kosong dalam tetapan: $name") } }
            val snapshotJson=JSONObject().put("format","kalendar-malaysia-backup").put("version",2).put("createdAt",System.currentTimeMillis())
            val snapshotStores=JSONObject()
            names.forEach { name ->
                val values=JSONObject()
                snapshots.getValue(name).forEach { (key,value) ->
                    val item=when(value) {
                        is String -> JSONObject().put("type","s").put("value",value)
                        is Boolean -> JSONObject().put("type","b").put("value",value)
                        is Int -> JSONObject().put("type","i").put("value",value)
                        is Long -> JSONObject().put("type","l").put("value",value)
                        is Float -> JSONObject().put("type","f").put("value",value.toDouble())
                        is Set<*> -> JSONObject().put("type","ss").put("value",JSONArray(value.map { it.toString() }))
                        else -> error("Tidak dapat membuat snapshot: $key")
                    }
                    values.put(key,item)
                }
                snapshotStores.put(name,values)
            }
            snapshotJson.put("preferences",snapshotStores)
            context.openFileOutput("kalendar-malaysia-pre-restore.json",Context.MODE_PRIVATE).bufferedWriter().use { it.write(snapshotJson.toString(2)) }
            snapshotAvailable=true

            fun writeStore(name:String, values:Map<String,Any>) {
                val editor=context.getSharedPreferences(name,Context.MODE_PRIVATE).edit().clear()
                values.forEach { (key,value) ->
                    when(value) {
                        is String -> editor.putString(key,value)
                        is Boolean -> editor.putBoolean(key,value)
                        is Int -> editor.putInt(key,value)
                        is Long -> editor.putLong(key,value)
                        is Float -> editor.putFloat(key,value)
                        is Set<*> -> editor.putStringSet(key,value.filterIsInstance<String>().toSet())
                    }
                }
                check(editor.commit()) { "Gagal memulihkan $name." }
            }
            try {
                names.forEach { name -> writeStore(name,validated.getValue(name)) }
            } catch (failure:Exception) {
                names.forEach { name -> runCatching { writeStore(name,snapshots.getValue(name)) } }
                throw failure
            }
            previousEventIds.filterNot { oldId -> eventList.any { it.id == oldId } }.forEach { ReminderScheduler.cancel(context,it) }
            events=eventList
            ReminderScheduler.rescheduleAll(context)
            state=context.getSharedPreferences("calendar",0).getString("state","Semua Negeri") ?: "Semua Negeri"
            english=context.getSharedPreferences("calendar",0).getBoolean("english",false)
            themeId=context.getSharedPreferences("calendar",0).getString("theme_id","jalur") ?: "jalur"
            salaryDay=context.getSharedPreferences("calendar",0).getInt("private_salary_day",25).toString()
            prayerZone=context.getSharedPreferences("calendar_prayer",0).getString("zone","SGR01") ?: "SGR01"
        }.onSuccess {
            backupStatus="Restore berjaya. Snapshot sebelum restore disimpan dalam storan dalaman; alarm lama dibatalkan dan peringatan baharu dipasang semula."
        }.onFailure { backupStatus="Restore gagal: ${it.message}" }
    }
    LaunchedEffect(events,state,english,themeId,prayerZone,salaryDay,selectedDeviceCalendarId,remindersEnabled,reminderSoundEnabled,reminderVibrationEnabled,celebrationMessagesEnabled) {
        runCatching { writeAutomaticBackup(context) }
            .onSuccess { autoBackupStatus = ui("Backup automatik dikemas kini pada peranti ini.","Automatic backup updated on this device.",english) }
            .onFailure { autoBackupStatus = ui("Backup automatik gagal.","Automatic backup failed.",english) }
    }
    LaunchedEffect(prayerZone) {
        prayerRows = PrayerTimesRepository.cached(context, prayerZone, YearMonth.now())
        prayerRows = PrayerTimesRepository.refresh(context, prayerZone, YearMonth.now())
    }
    val locale = if (english) Locale.UK else Locale("ms","MY")
    var data by remember { mutableStateOf(loadHolidayData(context, YearMonth.now().year)) }
    var dataUpdated by remember { mutableStateOf(false) }
    LaunchedEffect(month.year) {
        data = loadHolidayData(context, month.year)
        dataUpdated = context.getSharedPreferences("calendar",0).getLong("calendar_updated_${month.year}",0L) > 0L
        refreshHolidayData(context, month.year)?.let { data = it; dataUpdated = true }
        salaryData = loadSalaryData(context, month.year)
        refreshSalaryData(context, month.year)?.let { salaryData = it }
        officialSchedules = OfficialSchedulesRepository.cached(context, month.year)
        officialSchedules = OfficialSchedulesRepository.refresh(context, month.year)
    }
    var refreshRunning by remember { mutableStateOf(false) }
    var refreshStatus by remember { mutableStateOf("Kemas kini automatik semasa aplikasi dibuka.") }
    var lastRefresh by remember { mutableStateOf(context.getSharedPreferences("calendar",0).getString("last_manual_refresh", "") ?: "") }
    val refreshScope = rememberCoroutineScope()
    var gpsStatus by remember { mutableStateOf("Lokasi belum dikesan") }
    var gpsBusy by remember { mutableStateOf(false) }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        val allowed = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true || grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (allowed) refreshScope.launch {
            gpsBusy = true
            gpsStatus = ui("Mengesan lokasi dan zon solat…", "Detecting location and prayer zone…", english)
            val zone = GpsZoneResolver.detectZone(context)
            if (zone != null) {
                prayerZone = zone
                context.getSharedPreferences("calendar_prayer",0).edit().putString("zone",zone).apply()
                gpsStatus = ui("Kawasan dikesan: ${prayerAreaName(zone)} • Zon $zone", "Detected area: ${prayerAreaDisplay(zone,true)} • Zone $zone", english)
            } else gpsStatus = ui("Lokasi/zon tidak dapat dipastikan. Pilih zon secara manual.", "Could not confirm location/zone. Select the zone manually.", english)
            gpsBusy = false
        } else gpsStatus = ui("Kebenaran lokasi tidak diberikan. Pilihan zon manual masih tersedia.", "Location permission was not granted. Manual zone selection remains available.", english)
    }
    LaunchedEffect(Unit) {
        ReminderScheduler.ensureChannel(context)
        ReminderScheduler.rescheduleAll(context)
        refreshHolidayData(context, YearMonth.now().year)?.let { data = it; dataUpdated = true }
        refreshSalaryData(context, YearMonth.now().year)?.let { salaryData = it }
        prayerRows = PrayerTimesRepository.refresh(context, prayerZone, YearMonth.now())
        officialSchedules = OfficialSchedulesRepository.refresh(context, YearMonth.now().year)
    }
    val dateKey = selected.toString()
    val holidayNames = remember(data) {
        val a = data?.optJSONArray("holidays") ?: JSONArray()
        (0 until a.length()).map { a.getJSONObject(it) }
    }
    val selectedGroup = if (state in listOf("Kedah","Kelantan","Terengganu")) "A" else "B"
    val schoolBreaks = remember(data, state) {
        val breaks = data?.optJSONObject("schoolTerms")?.optJSONObject("breaks") ?: JSONObject()
        val groups = if (state == "Semua Negeri" || state == "Persekutuan") listOf("A", "B") else listOf(selectedGroup)
        groups.flatMap { group ->
            val a = breaks.optJSONArray(group) ?: JSONArray()
            (0 until a.length()).map { row -> Pair(group, a.getJSONArray(row)) }
        }
    }
    val selectedHolidays = holidayNames.filter { h ->
        h.optString("date") == dateKey && holidayAppliesToState(h, state)
    }
    val selectedBreaks = schoolBreaks.filter { (_, period) -> dateKey >= period.optString(0) && dateKey <= period.optString(1) }
    val selectedEvents = events.filter { it.date == dateKey }

    MaterialTheme(colorScheme = lightColorScheme(primary=activeTheme.accent, onPrimary=if(themeId=="malam") Ink else Color.White, secondary=activeTheme.blue, onSecondary=Color.White, tertiary=activeTheme.gold, background=activeTheme.canvas, surface=activeTheme.surface, onSurface=Ink)) {
        Scaffold(containerColor=activeTheme.canvas, bottomBar={
            NavigationBar(containerColor=activeTheme.surface) {
                listOf(ui("Kalendar","Calendar",english),ui("Acara","Events",english),ui("Ingat","Reminders",english),ui("Solat","Prayer",english),ui("Gaji","Payday",english),ui("Tetapan","Settings",english)).forEachIndexed { i,label ->
                    NavigationBarItem(selected=tab==i,onClick={tab=i},icon={
                        Icon(listOf(Icons.Default.CalendarMonth,Icons.Default.Event,Icons.Default.Notifications,Icons.Default.AccessTime,Icons.Default.Payments,Icons.Default.Settings)[i],null)
                    },label={Text(label,fontSize=9.sp,maxLines=1,softWrap=false,letterSpacing=(-0.25).sp)})
                }
            }
        }) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).padding(horizontal=12.dp)
                    .drawBehind {
                        // Corak geometri songket yang lembut di seluruh latar kandungan.
                        val step = 52.dp.toPx()
                        val motif = activeTheme.accent.copy(alpha = 0.075f)
                        var y = step * 0.5f
                        while (y < size.height) {
                            var x = step * 0.5f
                            while (x < size.width) {
                                val r = 10.dp.toPx()
                                drawLine(motif, Offset(x, y-r), Offset(x+r, y), strokeWidth=1.dp.toPx())
                                drawLine(motif, Offset(x+r, y), Offset(x, y+r), strokeWidth=1.dp.toPx())
                                drawLine(motif, Offset(x, y+r), Offset(x-r, y), strokeWidth=1.dp.toPx())
                                drawLine(motif, Offset(x-r, y), Offset(x, y-r), strokeWidth=1.dp.toPx())
                                // Titik emas di tengah memberi sentuhan tenunan songket.
                                drawCircle(activeTheme.gold.copy(alpha=0.10f), radius=1.5.dp.toPx(), center=Offset(x,y))
                                x += step
                            }
                            y += step
                        }
                        // Jalur lengkung halus di sisi sebagai aksen bunga raya abstrak.
                        val floral = activeTheme.blue.copy(alpha = 0.035f)
                        val radius = 34.dp.toPx()
                        for (yCenter in listOf(size.height * 0.18f, size.height * 0.52f, size.height * 0.84f)) {
                            val xCenter = if (yCenter == size.height * 0.52f) size.width else 0f
                            for (i in 0 until 5) {
                                val angle = (i * 72.0 * Math.PI / 180.0)
                                val px = xCenter + kotlin.math.cos(angle).toFloat() * radius
                                val py = yCenter + kotlin.math.sin(angle).toFloat() * radius
                                drawCircle(floral, radius=12.dp.toPx(), center=Offset(px,py))
                            }
                        }
                    }
                    .verticalScroll(androidx.compose.foundation.rememberScrollState())
            ) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment=Alignment.CenterVertically) { Text("🇲🇾",fontSize=19.sp); Spacer(Modifier.width(5.dp)); Text("KALENDAR MALAYSIA",color=activeTheme.blue,fontSize=11.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=1.5.sp) }
                        Text(listOf(ui("Rancang hari anda.","Plan your day.",english),ui("Acara peribadi","Personal events",english),ui("Peringatan anda","Your reminders",english),ui("Waktu solat","Prayer times",english),ui("Gaji & kewangan","Salary & finance",english),ui("Tetapan kalendar","Calendar settings",english))[tab],color=Ink,fontSize=20.sp,fontWeight=FontWeight.Bold,maxLines=2)
                    }
                    IconButton(onClick={
                        if (!refreshRunning) refreshScope.launch {
                            refreshRunning = true
                            refreshStatus = ui("Sedang mengemas kini sumber data…","Updating data sources…",english)
                            val year = month.year
                            val holidayResult = refreshHolidayData(context, year)
                            if (holidayResult != null) data = holidayResult
                            val prayerResult = PrayerTimesRepository.refresh(context, prayerZone, YearMonth.now())
                            prayerRows = prayerResult
                            val salaryResult = refreshSalaryData(context, year)
                            if (salaryResult != null) salaryData = salaryResult
                            val holidayOk = holidayResult != null
                            val prayerOk = prayerResult.isNotEmpty()
                            val salaryOk = salaryResult != null
                            val successful = listOf(holidayOk,prayerOk,salaryOk).count { it }
                            val status = ui("Kemas kini selesai: $successful/3 sumber berjaya. Hijri dipaparkan melalui pengiraan kalendar peranti; tarikh rasmi Islam tertakluk pengisytiharan Malaysia.", "Update complete: $successful/3 sources succeeded. Hijri dates are calculated by the device calendar; official Malaysian Islamic dates remain subject to announcement.", english)
                            refreshStatus = status
                            dataUpdated = holidayOk
                            lastRefresh = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm",Locale.getDefault()).format(java.util.Date())
                            context.getSharedPreferences("calendar",0).edit().putString("last_manual_refresh",lastRefresh).apply()
                            refreshRunning = false
                        }
                    }, enabled=!refreshRunning) {
                        if (refreshRunning) CircularProgressIndicator(modifier=Modifier.size(25.dp),strokeWidth=2.dp)
                        else Icon(Icons.Default.Sync,null,tint=Teal,modifier=Modifier.size(30.dp))
                    }
                }
                Text(refreshStatus,color=Muted,fontSize=10.sp,modifier=Modifier.fillMaxWidth().padding(bottom=2.dp))
                if (lastRefresh.isNotBlank()) Text(ui("Kemas kini terakhir: ","Last updated: ",english)+lastRefresh,color=Muted,fontSize=9.sp)
                Spacer(Modifier.height(7.dp))
                when(tab) {
                    0 -> {
                        Card(shape=RoundedCornerShape(20.dp),colors=CardDefaults.cardColors(containerColor=activeTheme.blue),modifier=Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(horizontal=13.dp, vertical=9.dp)) {
                                Text(ui("HARI INI","TODAY",english)+" • $state",color=Color(0xFF8ADBD2),fontSize=11.sp,fontWeight=FontWeight.Bold)
                                Text(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy",locale)).replaceFirstChar{it.uppercase(locale)},color=Color.White,fontSize=15.sp,fontWeight=FontWeight.SemiBold)
                                Text(ui("Hijri: ${hijriLabel(LocalDate.now())}","Hijri: ${hijriLabel(LocalDate.now(),true)}",english),color=Color(0xFF8ADBD2),fontSize=12.sp)
                                Text(ui("Kalendar • Cuti • Peristiwa Malaysia","Calendar • Holidays • Malaysian events",english),color=Color(0xFFB9C8D4),fontSize=12.sp)
                            }
                        }
                        Column(Modifier.fillMaxWidth().padding(top=3.dp,bottom=2.dp),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                                Text(month.month.getDisplayName(TextStyle.FULL,locale).replaceFirstChar{it.uppercase(locale)}+" "+month.year,color=Ink,fontSize=20.sp,fontWeight=FontWeight.Bold,maxLines=1,softWrap=false,modifier=Modifier.weight(1f))
                                IconButton(onClick={month=month.minusMonths(1)},modifier=Modifier.size(40.dp)){Text("‹",fontSize=27.sp,color=Teal)}
                                IconButton(onClick={month=month.plusMonths(1)},modifier=Modifier.size(40.dp)){Text("›",fontSize=27.sp,color=Teal)}
                            }
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
                                TextButton(onClick={month=YearMonth.now();selected=LocalDate.now()}){Text(ui("Hari ini","Today",english))}
                                TextButton(onClick={android.app.DatePickerDialog(context,{_,y,m,d->selected=LocalDate.of(y,m+1,d);month=YearMonth.from(selected)},month.year,month.monthValue-1,selected.dayOfMonth).show()}){Text(ui("Sasar tarikh","Jump",english))}
                            }
                        }
                        CalendarGrid(month,selected,events,selectedHolidaysForMonth(holidayNames, state),schoolBreaks,gridHeight=336.dp,english=english,dayTextColor=if(themeId=="malam") Color(0xFFF4F7FB) else Ink,selectedColor=activeTheme.accent,state=state){selected=it}
                        Spacer(Modifier.height(4.dp))
                        Card(shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(horizontal=10.dp, vertical=7.dp)) {
                                Text(selected.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy",locale)).replaceFirstChar{it.uppercase(locale)},fontWeight=FontWeight.Bold,color=Ink)
                                Text(ui("Hijri: ${hijriLabel(selected)}","Hijri: ${hijriLabel(selected,true)}",english),color=Teal,fontSize=10.sp)
                                islamicOccasion(selected)?.let { Text("🕌 $it",color=Ink,fontSize=11.sp,fontWeight=FontWeight.SemiBold) }
                                if(selectedHolidays.isEmpty() && selectedBreaks.isEmpty() && selectedEvents.isEmpty()) Text(ui("Tiada acara direkodkan.","No events recorded.",english),color=Muted,fontSize=12.sp)
                                selectedHolidays.forEach { h -> Row(verticalAlignment=Alignment.CenterVertically) { Text(celebrationIcon(h.optString("name"))+"  ",fontSize=20.sp); Text(holidayTitle(h.optString("name"),english),color=Teal,fontSize=15.sp,fontWeight=FontWeight.Bold) } }
                                selectedBreaks.forEach { (group, period) -> Text("🎒 "+(if(english) "Group $group • " else "Kumpulan $group • ")+(if(english) period.optString(2).replace("Cuti Penggal","Term Break").replace("Cuti Pertengahan Tahun","Mid-year Break").replace("Cuti Akhir Tahun","Year-end Break") else period.optString(2)),color=if(group=="A") Color(0xFF9A5A00) else Color(0xFF245A9B),fontSize=13.sp,fontWeight=FontWeight.SemiBold) }
                                selectedEvents.forEach { Text("• "+it.title+(if(it.note.isBlank()) "" else " — "+it.note),color=Ink,fontSize=13.sp) }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Button(onClick={title="";note="";eventDate=selected.toString();eventTime="09:00";eventCategory="other";birthDate="";eventAttachments=emptyList();eventFormError="";showAdd=true},modifier=Modifier.fillMaxWidth()) { Icon(Icons.Default.Add,null); Spacer(Modifier.width(6.dp)); Text(ui("Tambah acara","Add event",english),fontSize=12.sp) }
                    }
                    1 -> {
                        Row(Modifier.fillMaxWidth().padding(bottom=10.dp),horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.CenterVertically) {
                            FilterChip(modifier=Modifier.weight(1f),selected=eventSection==0,onClick={eventSection=0},label={Text(ui("Acara Saya","My Events",english),fontSize=11.sp,maxLines=1,softWrap=false)},leadingIcon={Icon(Icons.Default.Event,null,Modifier.size(16.dp))})
                            FilterChip(modifier=Modifier.weight(1.2f),selected=eventSection==1,onClick={eventSection=1},label={Text(ui("Acara Kalendar","Calendar Events",english),fontSize=11.sp,maxLines=1,softWrap=false)},leadingIcon={Icon(Icons.Default.CalendarMonth,null,Modifier.size(16.dp))})
                            FilterChip(modifier=Modifier.weight(0.9f),selected=eventSection==2,onClick={eventSection=2},label={Text("ALL Events",fontSize=11.sp,maxLines=1,softWrap=false)},leadingIcon={Icon(Icons.Default.ViewList,null,Modifier.size(16.dp))})
                        }
                        if(eventSection==0) {
                            Row(Modifier.fillMaxWidth().padding(top=2.dp,bottom=10.dp),verticalAlignment=Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(ui("Acara peribadi","Personal events",english),color=Ink,fontSize=17.sp,fontWeight=FontWeight.Bold)
                                    Text(ui("Semua acara yang anda simpan","All events saved by you",english),color=Muted,fontSize=11.sp)
                                }
                                Surface(shape=RoundedCornerShape(50),color=activeTheme.surface) {
                                    Text("${events.size} "+ui("acara","events",english),modifier=Modifier.padding(horizontal=12.dp,vertical=7.dp),color=Teal,fontSize=11.sp,fontWeight=FontWeight.SemiBold)
                                }
                            }
                            val personalEvents=events.sortedBy { it.date }
                            if(personalEvents.isEmpty()) Text(ui("Belum ada acara peribadi. Tekan Tambah acara untuk bermula.","No personal events yet. Tap Add event to begin.",english),color=Muted,modifier=Modifier.padding(12.dp))
                            personalEvents.forEach { e ->
                                EventCard(e,onEdit={editingEventId=e.id;title=e.title;note=e.note;eventDate=e.date;eventTime=e.time;eventCategory=e.category;birthDate=e.birthDate;eventAttachments=e.attachments;eventFormError="";showAdd=true},onDelete={ReminderScheduler.cancel(context,e.id);events=events.filterNot{it.id==e.id};saveEvents(context,events)},onOpen={selected=LocalDate.parse(e.date);month=YearMonth.from(selected);tab=0},english=english)
                            }
                        } else if(eventSection==1) {
                            Text(ui("Cuti umum dan cuti sekolah sepanjang tahun yang dipilih.","Public holidays and school breaks throughout the selected year.",english),color=Muted,fontSize=12.sp)
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                                TextButton(onClick={month=month.minusYears(1)}){Text("‹ "+(month.year-1))}
                                Text(month.year.toString(),fontWeight=FontWeight.Bold,color=Ink,fontSize=18.sp)
                                TextButton(onClick={month=month.plusYears(1)}){Text((month.year+1).toString()+" ›")}
                            }
                            val yearHolidays=holidayNames.filter { h ->
                                runCatching { LocalDate.parse(h.optString("date")).year==month.year }.getOrDefault(false) && holidayAppliesToState(h,state)
                            }.sortedBy { it.optString("date") }
                            val yearBreaks=schoolBreaks.filter { (_,p) ->
                                runCatching { LocalDate.parse(p.optString(0)).year<=month.year && LocalDate.parse(p.optString(1)).year>=month.year }.getOrDefault(false)
                            }.sortedBy { it.second.optString(0) }
                            if(yearHolidays.isEmpty() && yearBreaks.isEmpty()) Text(ui("Tiada data acara kalendar untuk tahun ini.","No calendar event data for this year.",english),color=Muted,modifier=Modifier.padding(12.dp))
                            yearHolidays.forEach { h ->
                                val d=runCatching { LocalDate.parse(h.optString("date")) }.getOrNull()
                                if(d!=null) Card(Modifier.fillMaxWidth().padding(vertical=3.dp).clickable { selected=d;month=YearMonth.from(d);tab=0 },shape=RoundedCornerShape(14.dp),colors=CardDefaults.cardColors(containerColor=activeTheme.surface)) {
                                    Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                                        Text(celebrationIcon(h.optString("name")),fontSize=22.sp)
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(holidayTitle(h.optString("name"),english),color=Ink,fontWeight=FontWeight.SemiBold)
                                            Text(d.format(DateTimeFormatter.ofPattern("EEEE, dd MMMM",locale)),color=Teal,fontSize=11.sp)
                                        }
                                        Icon(Icons.Default.ChevronRight,null,tint=Muted)
                                    }
                                }
                            }
                            yearBreaks.forEach { (group,p) ->
                                val start=runCatching { LocalDate.parse(p.optString(0)) }.getOrNull()
                                val end=runCatching { LocalDate.parse(p.optString(1)) }.getOrNull()
                                if(start!=null && end!=null) Card(Modifier.fillMaxWidth().padding(vertical=3.dp),shape=RoundedCornerShape(14.dp),colors=CardDefaults.cardColors(containerColor=activeTheme.surface)) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text("🎒 "+p.optString(2),color=Ink,fontWeight=FontWeight.SemiBold)
                                        Text(ui("Kumpulan $group • $start hingga $end","Group $group • $start to $end",english),color=Teal,fontSize=11.sp)
                                    }
                                }
                            }
                        } else {
                            Text(ui("Semua acara peribadi, cuti umum dan cuti sekolah dalam satu senarai.","All personal events, public holidays and school breaks in one list.",english),color=Muted,fontSize=12.sp)
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                                TextButton(onClick={month=month.minusYears(1)}){Text("‹ "+(month.year-1))}
                                Text(month.year.toString(),fontWeight=FontWeight.Bold,color=Ink,fontSize=18.sp)
                                TextButton(onClick={month=month.plusYears(1)}){Text((month.year+1).toString()+" ›")}
                            }
                            val allPersonal=events.filter { runCatching { LocalDate.parse(it.date).year==month.year }.getOrDefault(false) }
                            val allHolidays=holidayNames.filter { h -> runCatching { LocalDate.parse(h.optString("date")).year==month.year }.getOrDefault(false) && holidayAppliesToState(h,state) }
                                .distinctBy { "${it.optString("date")}|${it.optString("name")}|${it.optString("type")}" }
                            val allBreaks=schoolBreaks.filter { (_,p) -> runCatching { LocalDate.parse(p.optString(0)).year<=month.year && LocalDate.parse(p.optString(1)).year>=month.year }.getOrDefault(false) }
                                .distinctBy { (group,p) -> "$group|${p.optString(0)}|${p.optString(1)}|${p.optString(2)}" }
                            data class AllEventItem(val date:LocalDate,val order:Int,val time:String,val title:String,val personal:CalendarEvent?=null,val holiday:JSONObject?=null,val school:Pair<String,JSONArray>?=null)
                            val allItems = buildList {
                                allPersonal.forEach { e -> runCatching { LocalDate.parse(e.date) }.getOrNull()?.let { add(AllEventItem(it,0,e.time,e.title,personal=e)) } }
                                allHolidays.forEach { h -> runCatching { LocalDate.parse(h.optString("date")) }.getOrNull()?.let { add(AllEventItem(it,1,"00:00",h.optString("name"),holiday=h)) } }
                                allBreaks.forEach { (group,p) ->
                                    val startDate=runCatching { LocalDate.parse(p.optString(0)) }.getOrNull()
                                    val endDate=runCatching { LocalDate.parse(p.optString(1)) }.getOrNull()
                                    if(startDate!=null && endDate!=null) {
                                        val displayDate=if(startDate.year<month.year) LocalDate.of(month.year,1,1) else startDate
                                        add(AllEventItem(displayDate,2,"00:00",p.optString(2),school=group to p))
                                    }
                                }
                            }.sortedWith(compareBy<AllEventItem> { it.date }.thenBy { it.order }.thenBy { it.time }.thenBy { it.title.lowercase(Locale.ROOT) })
                            AssistChip(onClick={},label={Text("${allPersonal.size} "+ui("Acara saya","Personal",english))},leadingIcon={Icon(Icons.Default.Event,null)})
                            AssistChip(onClick={},label={Text("${allHolidays.size} "+ui("Cuti umum","Public holidays",english))},leadingIcon={Icon(Icons.Default.Flag,null)})
                            AssistChip(onClick={},label={Text("${allBreaks.size} "+ui("Cuti sekolah","School breaks",english))},leadingIcon={Icon(Icons.Default.School,null)})
                            if(allItems.isEmpty()) Text(ui("Tiada acara untuk tahun ini.","No events for this year.",english),color=Muted,modifier=Modifier.padding(12.dp))
                            allItems.forEach { item ->
                                val d=item.date
                                when {
                                    item.personal!=null -> {
                                        val e=item.personal
                                        EventCard(e,onEdit={editingEventId=e.id;title=e.title;note=e.note;eventDate=e.date;eventTime=e.time;eventCategory=e.category;birthDate=e.birthDate;eventAttachments=e.attachments;showAdd=true},onDelete={ReminderScheduler.cancel(context,e.id);events=events.filterNot{it.id==e.id};saveEvents(context,events)},onOpen={selected=LocalDate.parse(e.date);month=YearMonth.from(selected);tab=0},english=english)
                                    }
                                    item.holiday!=null -> {
                                        val h=item.holiday
                                        Card(Modifier.fillMaxWidth().padding(vertical=3.dp).clickable { selected=d;month=YearMonth.from(d);tab=0 },shape=RoundedCornerShape(14.dp),colors=CardDefaults.cardColors(containerColor=activeTheme.surface)) {
                                            Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                                                Text(celebrationIcon(h.optString("name")),fontSize=22.sp)
                                                Spacer(Modifier.width(10.dp))
                                                Column(Modifier.weight(1f)) {
                                                    Text(holidayTitle(h.optString("name"),english),color=Ink,fontWeight=FontWeight.SemiBold)
                                                    Text(d.format(DateTimeFormatter.ofPattern("EEEE, dd MMMM",locale)),color=Teal,fontSize=11.sp)
                                                }
                                                Icon(Icons.Default.ChevronRight,null,tint=Muted)
                                            }
                                        }
                                    }
                                    item.school!=null -> {
                                        val (group,p)=item.school
                                        val start=runCatching { LocalDate.parse(p.optString(0)) }.getOrNull()
                                        val end=runCatching { LocalDate.parse(p.optString(1)) }.getOrNull()
                                        if(start!=null && end!=null) Card(Modifier.fillMaxWidth().padding(vertical=3.dp).clickable { selected=d;month=YearMonth.from(d);tab=0 },shape=RoundedCornerShape(14.dp),colors=CardDefaults.cardColors(containerColor=activeTheme.surface)) {
                                            Column(Modifier.padding(12.dp)) {
                                                Text("🎒 "+p.optString(2),color=Ink,fontWeight=FontWeight.SemiBold)
                                                Text(ui("Kumpulan $group • $start hingga $end","Group $group • $start to $end",english),color=Teal,fontSize=11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        val upcoming = events.filter { runCatching { java.time.LocalDateTime.parse("${it.date}T${it.time}:00") }.getOrNull()?.isAfter(java.time.LocalDateTime.now()) == true }.sortedBy { it.date + "T" + it.time }
                        val past = events.size - upcoming.size
                        Card(shape=RoundedCornerShape(18.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),modifier=Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                Text(ui("Peringatan anda","Your reminders",english),color=Ink,fontWeight=FontWeight.Bold,fontSize=18.sp)
                                Text(ui("Peringatan acara dijadualkan mengikut tarikh dan masa yang anda tetapkan.","Event reminders are scheduled using the date and time you set.",english),color=Muted,fontSize=12.sp)
                                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                    AssistChip(onClick={},label={Text("${upcoming.size} "+ui("akan datang","upcoming",english))},leadingIcon={Icon(Icons.Default.NotificationsActive,null)})
                                    AssistChip(onClick={},label={Text("${past} "+ui("telah berlalu","past",english))},leadingIcon={Icon(Icons.Default.EventAvailable,null)})
                                }
                                if (!reminderPermissionGranted && android.os.Build.VERSION.SDK_INT >= 33) {
                                    Button(onClick={reminderPermission.launch(Manifest.permission.POST_NOTIFICATIONS)},modifier=Modifier.fillMaxWidth()) { Icon(Icons.Default.Notifications,null); Spacer(Modifier.width(6.dp)); Text(ui("Benarkan notifikasi","Allow notifications",english)) }
                                    Text(ui("Kebenaran notifikasi diperlukan supaya peringatan boleh dipaparkan.","Notification permission is required to show reminders.",english),color=Muted,fontSize=11.sp)
                                } else Text(ui("Notifikasi peringatan dijadualkan pada telefon. Penjimatan bateri mungkin mempengaruhi ketepatan masa.","Reminder notifications are scheduled on this phone. Battery optimisation may affect delivery timing.",english),color=Muted,fontSize=11.sp)
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
                                    if (!alarmManager.canScheduleExactAlarms()) {
                                        OutlinedButton(
                                            onClick = {
                                                val intent = android.content.Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                                    this.data = android.net.Uri.parse("package:" + context.packageName)
                                                }
                                                runCatching { context.startActivity(intent) }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Default.Alarm,null)
                                            Spacer(Modifier.width(6.dp))
                                            Text(ui("Benarkan alarm tepat","Allow exact alarms",english))
                                        }
                                        Text(
                                            ui("Tanpa kebenaran ini, Android mungkin menghantar peringatan lewat. Peringatan biasa masih tersedia.","Without this access, Android may deliver reminders late. Standard reminders remain available.",english),
                                            color=Muted,fontSize=11.sp
                                        )
                                    } else {
                                        Text(ui("Alarm tepat dibenarkan oleh Android.","Exact alarms are allowed by Android.",english),color=Teal,fontSize=11.sp)
                                    }
                                }
                            }
                        }
                        Button(onClick={title="";note="";eventTime="09:00";eventCategory="other";birthDate="";eventDate=selected.toString();eventFormError="";showAdd=true},modifier=Modifier.fillMaxWidth()) { Icon(Icons.Default.Add,null); Spacer(Modifier.width(6.dp)); Text(ui("Tambah peringatan","Add reminder",english)) }
                        if (upcoming.isEmpty()) {
                            Card(shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth()) {
                                Column(Modifier.fillMaxWidth().padding(22.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.EventNote,null,tint=Muted,modifier=Modifier.size(38.dp))
                                    Text(ui("Tiada peringatan akan datang","No upcoming reminders",english),color=Ink,fontWeight=FontWeight.SemiBold)
                                    Text(ui("Tambah acara dan tetapkan masa untuk menerima notifikasi.","Add an event and set a time to receive a notification.",english),color=Muted,fontSize=12.sp,textAlign=TextAlign.Center)
                                }
                            }
                        } else upcoming.forEach { e -> EventCard(e,onEdit={editingEventId=e.id;title=e.title;note=e.note;eventDate=e.date;eventTime=e.time;eventCategory=e.category;birthDate=e.birthDate;eventAttachments=e.attachments;showAdd=true},onDelete={ReminderScheduler.cancel(context,e.id);events=events.filterNot{v->v.id==e.id};saveEvents(context,events)},onOpen={selected=LocalDate.parse(e.date);month=YearMonth.from(selected);tab=0}) }
                        val completed = events.filterNot { it in upcoming }
                        if (completed.isNotEmpty()) {
                            Text(ui("Peringatan terdahulu","Past reminders",english),color=Ink,fontWeight=FontWeight.Bold)
                            completed.forEach { e -> EventCard(e,onEdit={editingEventId=e.id;title=e.title;note=e.note;eventDate=e.date;eventTime=e.time;eventCategory=e.category;birthDate=e.birthDate;eventAttachments=e.attachments;showAdd=true},onDelete={ReminderScheduler.cancel(context,e.id);events=events.filterNot{v->v.id==e.id};saveEvents(context,events)},onOpen={selected=LocalDate.parse(e.date);month=YearMonth.from(selected);tab=0}) }
                        }
                    }
                    3 -> {
                        Card(shape=RoundedCornerShape(22.dp),colors=CardDefaults.cardColors(containerColor=activeTheme.surface),modifier=Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                Card(shape=RoundedCornerShape(16.dp),colors=CardDefaults.cardColors(containerColor=activeTheme.blue),modifier=Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(16.dp)) {
                                        Row(verticalAlignment=Alignment.CenterVertically) {
                                            Text(ui("Waktu solat Malaysia","Malaysia prayer times",english),fontWeight=FontWeight.Bold,color=Color.White,fontSize=18.sp,modifier=Modifier.weight(1f))
                                            Icon(Icons.Default.LocationOn,null,tint=Color(0xFFFFC928))
                                        }
                                        Text(ui("Jadual e-Solat JAKIM mengikut zon pilihan anda.","JAKIM e-Solat schedule based on your selected zone.",english),color=Color(0xFFB9D7EE),fontSize=12.sp)
                                        Text("${prayerAreaDisplay(prayerZone,english)} • $prayerZone",color=Color.White,fontWeight=FontWeight.SemiBold,fontSize=13.sp)
                                    }
                                }
                                Button(onClick={
                                    val fine = ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED
                                    val coarse = ContextCompat.checkSelfPermission(context,Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED
                                    if (fine || coarse) refreshScope.launch {
                                        gpsBusy=true
                                        gpsStatus=ui("Mengesan lokasi dan zon solat…","Detecting location and prayer zone…",english)
                                        val zone=GpsZoneResolver.detectZone(context)
                                        if(zone!=null){ prayerZone=zone; context.getSharedPreferences("calendar_prayer",0).edit().putString("zone",zone).apply(); gpsStatus=ui("Kawasan dikesan: ${prayerAreaName(zone)} • Zon $zone","Detected area: ${prayerAreaName(zone)} • Zone $zone",english) }
                                        else gpsStatus=ui("Lokasi/zon tidak dapat dipastikan. Pilih zon secara manual.","Could not confirm location/zone. Select the zone manually.",english)
                                        gpsBusy=false
                                    } else locationPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION))
                                },enabled=!gpsBusy,modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=MalaysiaBlue)) {
                                    if(gpsBusy) CircularProgressIndicator(Modifier.size(18.dp),color=Color.White,strokeWidth=2.dp) else Icon(Icons.Default.MyLocation,null)
                                    Spacer(Modifier.width(8.dp)); Text(ui("Kesan zon solat melalui GPS","Detect prayer zone with GPS",english))
                                }
                                Text(gpsStatus,color=Muted,fontSize=11.sp)
                                var showMalaysiaZonePicker by remember { mutableStateOf(false) }
                                val malaysiaPrayerZones = listOf(
                                    "JHR01" to "Pulau Aur dan Pulau Pemanggil",
                                    "JHR02" to "Johor Bahru, Kota Tinggi dan Kulai",
                                    "JHR03" to "Kluang dan Pontian",
                                    "JHR04" to "Batu Pahat, Muar, Segamat, Gemas dan Tangkak",
                                    "KDH01" to "Kota Setar, Kubang Pasu dan Pokok Sena",
                                    "KDH02" to "Kuala Muda, Yan dan Pendang",
                                    "KDH03" to "Padang Terap dan Sik",
                                    "KDH04" to "Baling",
                                    "KDH05" to "Bandar Baharu dan Kulim",
                                    "KDH06" to "Langkawi",
                                    "KDH07" to "Puncak Gunung Jerai",
                                    "KTN01" to "Kota Bharu, Bachok, Pasir Puteh dan kawasan berkaitan",
                                    "MLK01" to "Melaka",
                                    "NGS01" to "Jempol dan Tampin",
                                    "NGS02" to "Port Dickson, Seremban dan Kuala Pilah",
                                    "NGS03" to "Jelebu dan Rembau",
                                    "PHG01" to "Pulau Tioman",
                                    "PHG02" to "Kuantan, Pekan dan Muadzam Shah",
                                    "PHG03" to "Jerantut, Temerloh, Maran, Bera dan Chenor",
                                    "PHG04" to "Bentong, Raub dan Kuala Lipis",
                                    "PHG05" to "Genting Sempah, Janda Baik dan Bukit Tinggi",
                                    "PHG06" to "Cameron Highlands",
                                    "PNG01" to "Pulau Pinang",
                                    "PRK01" to "Tapah, Slim River dan Tanjung Malim",
                                    "PRK02" to "Ipoh, Batu Gajah, Kampar dan kawasan berkaitan",
                                    "PRK03" to "Sungai Siput, Kuala Kangsar dan kawasan berkaitan",
                                    "PRK04" to "Taiping, Bagan Serai dan Parit Buntar",
                                    "PRK05" to "Teluk Intan, Bagan Datuk dan kawasan berkaitan",
                                    "PRK06" to "Manjung, Pulau Pangkor dan kawasan berkaitan",
                                    "PRK07" to "Lenggong, Pengkalan Hulu dan Grik",
                                    "PLS01" to "Perlis",
                                    "SGR01" to "Hulu Selangor",
                                    "SGR02" to "Gombak",
                                    "SGR03" to "Petaling",
                                    "SGR04" to "Hulu Langat",
                                    "SGR05" to "Sepang",
                                    "SGR06" to "Sabak Bernam",
                                    "SGR07" to "Kuala Selangor",
                                    "SGR08" to "Klang",
                                    "SGR09" to "Kuala Langat",
                                    "SWK01" to "Limbang dan Lawas",
                                    "SWK02" to "Miri, Niah, Bekenu dan Sibuti",
                                    "SWK03" to "Bintulu, Tatau dan Sebauh",
                                    "SWK04" to "Sibu, Mukah, Dalat dan kawasan berkaitan",
                                    "SWK05" to "Kapit dan Belaga",
                                    "SWK06" to "Sarikei, Bintangor dan kawasan berkaitan",
                                    "SWK07" to "Samarahan, Simunjan dan Serian",
                                    "SWK08" to "Kuching, Bau dan Lundu",
                                    "SWK09" to "Sri Aman, Betong dan kawasan berkaitan",
                                    "SBH01" to "Sandakan, Beluran dan kawasan timur laut",
                                    "SBH02" to "Beluran, Telupid dan kawasan berkaitan",
                                    "SBH03" to "Lahad Datu, Kunak dan kawasan berkaitan",
                                    "SBH04" to "Tawau, Semporna dan kawasan berkaitan",
                                    "SBH05" to "Kudat, Kota Marudu dan Pitas",
                                    "SBH06" to "Kota Kinabalu, Penampang, Papar, Ranau dan kawasan berkaitan",
                                    "TRG01" to "Kuala Terengganu, Marang dan Kuala Nerus",
                                    "TRG02" to "Besut dan Setiu",
                                    "TRG03" to "Hulu Terengganu",
                                    "TRG04" to "Dungun dan Kemaman",
                                    "WLY01" to "Kuala Lumpur dan Putrajaya",
                                    "LBN01" to "Labuan"
                                )
                                OutlinedButton(onClick={showMalaysiaZonePicker=true},modifier=Modifier.fillMaxWidth()) {
                                    Text(ui("Pilih kawasan Malaysia • $prayerZone","Select Malaysian area • $prayerZone",english),color=activeTheme.accent)
                                }
                                if (showMalaysiaZonePicker) AlertDialog(
                                    onDismissRequest={showMalaysiaZonePicker=false},
                                    title={Text(ui("Pilih kawasan waktu solat Malaysia","Choose Malaysian prayer-time area",english),color=Ink)},
                                    text={LazyColumn(Modifier.heightIn(max=420.dp)){items(malaysiaPrayerZones){ (code,area) ->
                                        Column(Modifier.fillMaxWidth().clickable {
                                            prayerZone=code
                                            context.getSharedPreferences("calendar_prayer",0).edit().putString("zone",code).apply()
                                            showMalaysiaZonePicker=false
                                            refreshScope.launch { prayerRows=PrayerTimesRepository.refresh(context,code,YearMonth.now()) }
                                        }.padding(vertical=9.dp,horizontal=8.dp)) {
                                            Text(area,color=Ink,fontWeight=FontWeight.Medium,fontSize=14.sp)
                                            Text(code,color=activeTheme.accent,fontSize=12.sp)
                                        }
                                        Divider()
                                    }}},
                                    confirmButton={TextButton(onClick={showMalaysiaZonePicker=false}){Text(ui("Tutup","Close",english))}}
                                )
                                Spacer(Modifier.height(8.dp))
                                val todayPrayer = PrayerTimesRepository.today(prayerRows, LocalDate.now())
                                if (todayPrayer == null) Text(ui("Waktu solat belum diterima. Semak internet dan kod zon. Data cache digunakan jika tersedia.","Prayer times are unavailable. Check internet and zone code. Cached data is used when available.",english),color=Muted)
                                else {
                                    Text(ui("Tarikh: ","Date: ",english)+todayPrayer.date,color=Teal,fontWeight=FontWeight.SemiBold)
                                    listOf(ui("Imsak","Imsak",english) to todayPrayer.imsak,ui("Subuh","Fajr",english) to todayPrayer.fajr,ui("Syuruk","Sunrise",english) to todayPrayer.syuruk,ui("Zohor","Dhuhr",english) to todayPrayer.dhuhr,ui("Asar","Asr",english) to todayPrayer.asr,ui("Maghrib","Maghrib",english) to todayPrayer.maghrib,ui("Isyak","Isha",english) to todayPrayer.isha).forEach { (name,time) ->
                                        Row(Modifier.fillMaxWidth().padding(vertical=5.dp),horizontalArrangement=Arrangement.SpaceBetween) { Text(name,color=Ink); Text(time.ifBlank{"—"},color=Teal,fontWeight=FontWeight.Bold) }
                                    }
                                    Text(ui("Hijri: ","Hijri: ",english)+todayPrayer.hijri,color=Muted,fontSize=12.sp)
                                }
                                TextButton(onClick={ prayerRows=PrayerTimesRepository.cached(context,prayerZone,YearMonth.now()) }) { Text(ui("Muat semula","Refresh",english)) }
                            }
                        }
                    }
                    4 -> {
                        Card(shape=RoundedCornerShape(24.dp),colors=CardDefaults.cardColors(containerColor=activeTheme.surface),modifier=Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment=Alignment.CenterVertically) {
                                    Text("💳",fontSize=22.sp)
                                    Spacer(Modifier.width(9.dp))
                                    Text(ui("GAJI & KEWANGAN","PAYDAY & FINANCE",english),fontWeight=FontWeight.ExtraBold,color=activeTheme.blue,fontSize=12.sp)
                                }
                                Text(ui("Tarikh gaji penjawat awam ${month.year}","Public service salary dates ${month.year}",english),fontWeight=FontWeight.Bold,color=Ink,fontSize=21.sp,lineHeight=27.sp)
                                Text(ui("Jadual rasmi JANM. Tarikh gaji sektor swasta perlu ditetapkan mengikut majikan.","Official JANM schedule. Private-sector paydays should be set according to the employer.",english),color=Muted,fontSize=13.sp,lineHeight=20.sp)
                                val payments = salaryData?.optJSONArray("payments") ?: JSONArray()
                                if (payments.length() == 0) Text(ui("Jadual rasmi bagi tahun ini belum tersedia. Data akan dikemas kini apabila sumber JANM diterbitkan.","The official schedule for this year is not available yet. Data will update when JANM publishes it.",english),color=Muted,fontSize=12.sp)
                                (0 until payments.length()).forEach { i ->
                                    val item=payments.optJSONObject(i) ?: JSONObject()
                                    val paymentDate=runCatching{LocalDate.parse(item.optString("date"))}.getOrNull()
                                    if(paymentDate!=null) {
                                        Row(Modifier.fillMaxWidth().background(activeTheme.canvas.copy(alpha=0.72f),RoundedCornerShape(13.dp)).padding(horizontal=13.dp,vertical=13.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                                            Text(if(english) paymentDate.month.getDisplayName(TextStyle.FULL,Locale.ENGLISH) else paymentDate.month.getDisplayName(TextStyle.FULL,Locale("ms","MY")).replaceFirstChar{it.uppercase(Locale("ms","MY"))},color=Ink,fontSize=14.sp,fontWeight=FontWeight.Medium,modifier=Modifier.weight(1f))
                                            Text(paymentDate.format(DateTimeFormatter.ofPattern(if(english) "dd MMM yyyy" else "dd MMM yyyy",locale)),color=activeTheme.accent,fontSize=14.sp,fontWeight=FontWeight.Bold)
                                        }
                                    }
                                }
                                Divider(color=Muted.copy(alpha=0.25f))
                                Text(ui("Jadual pencen KWAP " + month.year,"KWAP pension schedule " + month.year,english),fontWeight=FontWeight.Bold,color=Ink,fontSize=16.sp)
                                if (officialSchedules.pensionPayments.isEmpty()) {
                                    Text(ui("Jadual pencen rasmi tahun " + month.year + " belum diterbitkan atau belum dapat disahkan. Data tahun lain tidak akan dipaparkan sebagai tahun ini.","The official pension schedule for " + month.year + " is not published or cannot yet be verified. Data from another year will not be shown as this year.",english),color=Muted,fontSize=12.sp)
                                } else {
                                    officialSchedules.pensionPayments.forEach { payment ->
                                        Row(Modifier.fillMaxWidth().background(activeTheme.canvas.copy(alpha=0.72f),RoundedCornerShape(12.dp)).padding(12.dp),horizontalArrangement=Arrangement.SpaceBetween) {
                                            Text(payment.month,color=Ink,fontSize=13.sp,modifier=Modifier.weight(1f))
                                            Text(payment.date,color=activeTheme.accent,fontSize=13.sp,fontWeight=FontWeight.Bold)
                                        }
                                    }
                                }
                                Text(
                                    if (officialSchedules.taxCheckedAt == 0L) ui("Status jadual cukai HASiL " + month.year + ": menunggu semakan sumber rasmi.","HASiL tax schedule " + month.year + ": waiting for official source check.",english)
                                    else if (officialSchedules.taxPublished) ui("Jadual cukai HASiL " + month.year + ": penerbitan dikesan.","HASiL tax schedule " + month.year + ": publication detected.",english)
                                    else ui("Jadual cukai HASiL " + month.year + ": belum diterbitkan atau belum dikesan pada sumber rasmi.","HASiL tax schedule " + month.year + ": not published or not detected on the official source.",english),
                                    color=Muted,fontSize=12.sp
                                )
                                Divider(color=Muted.copy(alpha=0.25f))
                                Text(ui("Gaji swasta / tarikh sendiri","Private salary / custom payday",english),fontWeight=FontWeight.Bold,color=Ink,fontSize=17.sp)
                                Text(ui("Tetapkan hari pembayaran biasa (1 hingga 31).","Set your usual payday (1 to 31).",english),color=Muted,fontSize=12.sp)
                                val customDay = salaryDay.toIntOrNull()?.takeIf { it in 1..31 }
                                if (customDay != null) Text(ui("Hari gaji pilihan: $customDay haribulan setiap bulan.","Selected payday: day $customDay of each month.",english),color=activeTheme.accent,fontWeight=FontWeight.SemiBold,fontSize=12.sp)
                                OutlinedTextField(value=salaryDay,onValueChange={salaryDay=it.filter(Char::isDigit).take(2)},label={Text(ui("Hari dalam bulan","Day of month",english))},singleLine=true,modifier=Modifier.fillMaxWidth())
                                Button(onClick={salaryDay.toIntOrNull()?.takeIf{it in 1..31}?.let{context.getSharedPreferences("calendar",0).edit().putInt("private_salary_day",it).apply()}},modifier=Modifier.fillMaxWidth()) { Text(ui("Simpan tarikh gaji sendiri","Save custom payday",english)) }
                                Text(ui("Sumber jadual penjawat awam: JANM. Data disegerakkan automatik apabila fail tahun berkenaan diterbitkan.","Public service salary source: JANM. Data syncs automatically when the relevant yearly file is published.",english),color=Muted,fontSize=11.sp,lineHeight=17.sp)
                            }
                        }
                    }
                    5 -> {
                        @Composable
                        fun section(key:String, title:String, summary:String, body:@Composable ColumnScope.()->Unit) {
                            SettingsAccordionSection(
                                title=if(english) settingEnglish(key).first else title, summary=if(english) settingEnglish(key).second else summary,
                                expanded=expandedSettingsSection==key,
                                onToggle={expandedSettingsSection=if(expandedSettingsSection==key) "" else key},
                                content=body
                            )
                            Spacer(Modifier.height(10.dp))
                        }
                        section("Kalendar & Cuti","Kalendar & Cuti","Pilihan negeri, cuti umum dan cuti sekolah.") {
                            Text(ui("Negeri dipilih: $state","Selected state: ${stateNameEnglish(state)}",english),color=Teal,fontWeight=FontWeight.SemiBold)
                            Text(ui("Paparan cuti umum dan cuti sekolah Kumpulan A/B mengikut negeri pilihan.","Public and school holidays for Group A/B follow the selected state.",english),color=Muted,fontSize=12.sp)
                            OutlinedButton(onClick={showStates=true},modifier=Modifier.fillMaxWidth()){Text(ui("Pilih negeri / Wilayah Persekutuan","Choose state / Federal Territory",english))}
                            Text(ui("Data cuti: ","Holiday data: ",english)+if(dataUpdated) ui("Dikemas kini","Updated",english) else ui("Cache / belum disegerakkan","Cached / not synced",english),color=Muted,fontSize=11.sp)
                        }
                        section("Penyegerakan Kalendar","Penyegerakan Kalendar","Google Calendar, kalendar telefon dan MYMEDIVIA.") {
                            Text(calendarSyncStatus,color=activeTheme.accent,fontWeight=FontWeight.SemiBold,fontSize=12.sp)
                            if(deviceCalendars.isEmpty() && DeviceCalendarSync.hasPermissions(context)) deviceCalendars=DeviceCalendarSync.calendars(context)
                            if(!DeviceCalendarSync.hasPermissions(context)) {
                                Button(onClick={calendarPermission.launch(arrayOf(Manifest.permission.READ_CALENDAR,Manifest.permission.WRITE_CALENDAR))},modifier=Modifier.fillMaxWidth()){Text(ui("Benarkan akses kalendar","Allow calendar access",english))}
                            } else {
                                deviceCalendars.forEach { cal ->
                                    Row(Modifier.fillMaxWidth().clickable { selectedDeviceCalendarId=cal.id;context.getSharedPreferences("calendar",0).edit().putLong("device_calendar_id",cal.id).apply() }.padding(vertical=5.dp),verticalAlignment=Alignment.CenterVertically) {
                                        RadioButton(selected=selectedDeviceCalendarId==cal.id,onClick={selectedDeviceCalendarId=cal.id;context.getSharedPreferences("calendar",0).edit().putLong("device_calendar_id",cal.id).apply()})
                                        Column(Modifier.weight(1f)){Text(cal.name,color=Ink,fontWeight=FontWeight.SemiBold);Text(cal.account,color=Muted,fontSize=10.sp)}
                                    }
                                }
                                Button(onClick={
                                    val id=selectedDeviceCalendarId
                                    if(id<0) calendarSyncStatus=ui("Pilih kalendar dahulu.","Select a calendar first.",english)
                                    else refreshScope.launch {
                                        calendarSyncStatus=ui("Sedang menyegerakkan…","Syncing…",english)
                                        runCatching { withContext(Dispatchers.IO) { DeviceCalendarSync.sync(context,id,events) } }
                                            .onSuccess { (merged,status) -> events=merged;saveEvents(context,merged);merged.forEach { ReminderScheduler.schedule(context,it.id,it.date,it.time,it.title,it.note) };calendarSyncStatus=status }
                                            .onFailure { calendarSyncStatus=ui("Sync gagal: ${it.message ?: "ralat tidak diketahui"}","Sync failed: ${it.message ?: "unknown error"}",english) }
                                    }
                                },modifier=Modifier.fillMaxWidth()){Text(ui("SYNC SEKARANG","SYNC NOW",english))}
                            }
                            Text(ui("Acara bertanda KMY diselaraskan dengan kalendar yang dipilih. Uji konflik dan pemadaman sebelum penggunaan kritikal.","KMY-tagged events sync with the selected calendar. Test conflicts and deletions before critical use.",english),color=Muted,fontSize=10.sp)
                        }
                        section("Peringatan & Notifikasi","Peringatan & Notifikasi","Tetapan notifikasi acara dan peringatan.") {
                            Text(ui("${events.size} acara disimpan pada peranti.","${events.size} events are stored on this device.",english),color=Ink)
                            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) { Text(ui("Peringatan acara","Event reminders",english),color=Ink,fontWeight=FontWeight.SemiBold); Text(ui("Hidupkan atau matikan semua peringatan berjadual.","Enable or disable all scheduled reminders.",english),color=Muted,fontSize=11.sp) }
                                Switch(checked=remindersEnabled,onCheckedChange={enabled ->
                                    remindersEnabled=enabled;reminderPrefs.edit().putBoolean("enabled",enabled).apply()
                                    if(enabled) ReminderScheduler.rescheduleAll(context) else events.forEach { ReminderScheduler.cancel(context,it.id) }
                                })
                            }
                            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                                Text(ui("Bunyi notifikasi","Notification sound",english),color=Ink,modifier=Modifier.weight(1f))
                                Switch(checked=reminderSoundEnabled,onCheckedChange={enabled -> reminderSoundEnabled=enabled;reminderPrefs.edit().putBoolean("sound",enabled).apply()})
                            }
                            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                                Text(ui("Getaran","Vibration",english),color=Ink,modifier=Modifier.weight(1f))
                                Switch(checked=reminderVibrationEnabled,onCheckedChange={enabled -> reminderVibrationEnabled=enabled;reminderPrefs.edit().putBoolean("vibration",enabled).apply()})
                            }
                            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) { Text(ui("Ucapan sambutan khas","Celebration messages",english),color=Ink,fontWeight=FontWeight.SemiBold); Text(ui("Ucapan hari lahir dan ulang tahun dalam notifikasi.","Birthday and anniversary messages in notifications.",english),color=Muted,fontSize=11.sp) }
                                Switch(checked=celebrationMessagesEnabled,onCheckedChange={enabled -> celebrationMessagesEnabled=enabled;reminderPrefs.edit().putBoolean("celebrations",enabled).apply()})
                            }
                            if(!reminderPermissionGranted && android.os.Build.VERSION.SDK_INT>=33) Button(onClick={reminderPermission.launch(Manifest.permission.POST_NOTIFICATIONS)},modifier=Modifier.fillMaxWidth()){Text(ui("Benarkan notifikasi","Allow notifications",english))}
                            OutlinedButton(onClick={
                                reminderTestStatus=runCatching { ReminderScheduler.sendTestNotification(context); "Notifikasi ujian dihantar sekarang." }.getOrElse { "Gagal: ${it.message ?: "ralat tidak diketahui"}" }
                                reminderDiagnosticsRefresh++
                            },modifier=Modifier.fillMaxWidth()){Text(ui("Hantar notifikasi ujian sekarang","Send test notification now",english))}
                            OutlinedButton(onClick={
                                reminderTestStatus=runCatching { ReminderScheduler.scheduleTestAlarm(context); "Alarm ujian didaftarkan. Kunci skrin dan tunggu kira-kira 1 minit." }.getOrElse { "Gagal daftar alarm: ${it.message ?: "ralat tidak diketahui"}" }
                                reminderDiagnosticsRefresh++
                            },modifier=Modifier.fillMaxWidth()){Text(ui("Uji alarm selepas 1 minit","Test alarm in 1 minute",english))}
                            if(reminderTestStatus.isNotBlank()) Text(reminderTestStatus,color=Ink,fontSize=12.sp)
                            val diagnosticText=remember(reminderDiagnosticsRefresh) { ReminderScheduler.diagnostics(context) }
                            if(diagnosticText.isNotBlank()) Text(ui("Log diagnostik terkini:","Latest diagnostic log:",english)+"\\n"+diagnosticText.lines().takeLast(5).joinToString("\\n"),color=Muted,fontSize=10.sp)
                            Button(onClick={tab=2},modifier=Modifier.fillMaxWidth()){Text(ui("Buka pengurusan peringatan","Open reminders",english))}
                            Text(ui("Ketepatan masa masih bergantung pada tetapan bateri dan kebenaran Android.","Delivery timing still depends on battery settings and Android permissions.",english),color=Muted,fontSize=10.sp)
                        }
                        section("Waktu Solat","Waktu Solat","Zon GPS, pilihan kawasan dan jadual JAKIM.") {
                            Text(ui("Zon semasa: $prayerZone • ${prayerAreaName(prayerZone)}","Current zone: $prayerZone • ${prayerAreaDisplay(prayerZone,true)}",english),color=Ink,fontWeight=FontWeight.SemiBold)
                            Button(onClick={tab=3},modifier=Modifier.fillMaxWidth()){Text(ui("Buka waktu solat dan GPS","Open prayer times and GPS",english))}
                            Text(ui("Jadual menggunakan e-Solat JAKIM; cache digunakan apabila tiada rangkaian.","Schedules use JAKIM e-Solat; cache is used offline.",english),color=Muted,fontSize=11.sp)
                        }
                        section("Gaji & Kewangan","Gaji & Kewangan","Gaji JANM, pencen KWAP dan tarikh pembayaran sendiri.") {
                            Button(onClick={tab=4},modifier=Modifier.fillMaxWidth()){Text(ui("Buka jadual gaji & kewangan","Open salary & finance",english))}
                            Text(ui("Sumber jadual penjawat awam: JANM","Public service schedule source: JANM",english),color=Muted,fontSize=10.sp)
                        }
                        section("Tema & Bahasa","Tema & Bahasa","Bahasa Melayu, English dan tema visual.") {
                            Row(verticalAlignment=Alignment.CenterVertically) {
                                Text(ui("Bahasa Melayu","English",english),color=activeTheme.accent,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
                                TextButton(onClick={english=false;context.getSharedPreferences("calendar",0).edit().putBoolean("english",false).apply()}){Text("BM")}
                                TextButton(onClick={english=true;context.getSharedPreferences("calendar",0).edit().putBoolean("english",true).apply()}){Text("EN")}
                            }
                            Text(ui("Pilih warna dan identiti visual aplikasi. Tema akan digunakan pada paparan utama, kad, navigasi dan elemen hiasan.","Choose the app colours and visual identity. The theme is applied across the home screen, cards, navigation and decorative elements.",english),color=Muted,fontSize=12.sp)
                            Card(shape=RoundedCornerShape(16.dp),colors=CardDefaults.cardColors(containerColor=activeTheme.blue),modifier=Modifier.fillMaxWidth()) {
                                Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                                    Row(verticalAlignment=Alignment.CenterVertically) {
                                        Text("🇲🇾",fontSize=24.sp)
                                        Spacer(Modifier.width(8.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text("KALENDAR MALAYSIA",color=Color.White,fontSize=12.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=1.sp)
                                            Text(activeTheme.name,color=activeTheme.gold,fontSize=11.sp,fontWeight=FontWeight.SemiBold)
                                        }
                                        Icon(Icons.Default.Palette,null,tint=activeTheme.gold)
                                    }
                                    Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                                        listOf(activeTheme.accent,activeTheme.blue,activeTheme.gold,activeTheme.surface).forEach { swatch ->
                                            Box(Modifier.weight(1f).height(9.dp).background(swatch,RoundedCornerShape(6.dp)))
                                        }
                                    }
                                }
                            }
                            malaysiaThemes.chunked(2).forEach { pair ->
                                Row(horizontalArrangement=Arrangement.spacedBy(8.dp),modifier=Modifier.fillMaxWidth()) {
                                    pair.forEach { option ->
                                        Card(modifier=Modifier.weight(1f).clickable {
                                            themeId=option.id
                                            context.getSharedPreferences("calendar",0).edit().putString("theme_id",option.id).apply()
                                        },shape=RoundedCornerShape(15.dp),
                                            border=if(themeId==option.id) androidx.compose.foundation.BorderStroke(2.dp,option.accent) else androidx.compose.foundation.BorderStroke(1.dp,option.blue.copy(alpha=0.16f)),
                                            colors=CardDefaults.cardColors(containerColor=option.surface)) {
                                            Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                                                Box(Modifier.fillMaxWidth().height(27.dp).background(option.blue,RoundedCornerShape(8.dp))) {
                                                    Row(Modifier.align(Alignment.CenterStart).padding(horizontal=7.dp),verticalAlignment=Alignment.CenterVertically) {
                                                        Text(if(option.id=="harimau") "🐅 🇲🇾" else "🇲🇾",fontSize=13.sp)
                                                        Spacer(Modifier.width(5.dp))
                                                        Box(Modifier.size(8.dp).background(option.gold,CircleShape))
                                                        Spacer(Modifier.width(4.dp))
                                                        Box(Modifier.size(8.dp).background(option.accent,CircleShape))
                                                    }
                                                }
                                                Text(option.name,color=if(option.id=="malam") Ink else Ink,fontSize=12.sp,fontWeight=FontWeight.Bold)
                                                Row(verticalAlignment=Alignment.CenterVertically) {
                                                    Box(Modifier.size(8.dp).background(option.accent,CircleShape))
                                                    Spacer(Modifier.width(5.dp))
                                                    Text(if(themeId==option.id) ui("Sedang digunakan","In use",english) else ui("Tekan untuk pilih","Tap to select",english),color=option.blue,fontSize=10.sp,fontWeight=if(themeId==option.id) FontWeight.Bold else FontWeight.Medium)
                                                }
                                            }
                                        }
                                    }
                                    if(pair.size==1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                        section("Privasi & Offline","Privasi & Offline","Data peribadi disimpan pada telefon dan fungsi asas boleh digunakan tanpa internet.") {
                            Text(ui("Acara dan tetapan disimpan secara setempat. Data sumber rasmi memerlukan internet untuk kemas kini; data cache boleh digunakan ketika offline.","Events and settings are stored locally. Official source updates require internet; cached data remains available offline.",english),color=Muted,fontSize=12.sp)
                        }
                        section("Maklumat Aplikasi","Maklumat Aplikasi","Tentang aplikasi, versi dan maklumat pembangun.") {
                            Card(shape=RoundedCornerShape(18.dp),colors=CardDefaults.cardColors(containerColor=activeTheme.surface),modifier=Modifier.fillMaxWidth()) {
                                Column(Modifier.fillMaxWidth().padding(16.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(9.dp)) {
                                    Text("🇲🇾",fontSize=38.sp)
                                    Text("KALENDAR MALAYSIA",color=activeTheme.blue,fontWeight=FontWeight.ExtraBold,fontSize=19.sp)
                                    Text(ui("Satu tempat untuk menyemak kalendar Malaysia, cuti umum, cuti sekolah, acara peribadi, peringatan, waktu solat dan tarikh gaji.","One place to check the Malaysian calendar, public holidays, school breaks, personal events, reminders, prayer times and payday dates.",english),color=Muted,textAlign=TextAlign.Center,fontSize=12.sp)
                                    Divider(color=Muted.copy(alpha=0.25f))
                                    Text(ui("Dibangunkan oleh","Developed by",english),color=Muted,fontSize=12.sp)
                                    Text("@NCP",color=activeTheme.accent,fontWeight=FontWeight.ExtraBold,fontSize=22.sp)
                                    Text(ui("Versi ${BuildConfig.VERSION_NAME} • Kod ${BuildConfig.VERSION_CODE}","Version ${BuildConfig.VERSION_NAME} • Code ${BuildConfig.VERSION_CODE}",english),color=Ink,fontWeight=FontWeight.SemiBold)
                                    Text(ui("Build CI: ${BuildConfig.CI_BUILD_NUMBER}","CI build: ${BuildConfig.CI_BUILD_NUMBER}",english),color=Muted,fontSize=11.sp)
                                    Text(ui("Tarikh binaan: ${BuildConfig.BUILD_DATE}","Build date: ${BuildConfig.BUILD_DATE}",english),color=Muted,fontSize=11.sp)
                                    Text(ui("Terima kasih kerana menggunakan Kalendar Malaysia.","Thank you for using Kalendar Malaysia.",english),color=Muted,fontSize=11.sp,textAlign=TextAlign.Center)
                                }
                            }
                        }
                        section("Backup & Restore","Backup & Restore","Eksport dan pulihkan data aplikasi tanpa Google Drive.") {
                            Text(ui("Backup automatik disimpan sebagai JSON dalam storan dalaman aplikasi setiap kali data atau tetapan berubah. Fail ini kekal pada telefon ini; untuk pindah ke telefon lain, gunakan eksport manual.","Automatic JSON backup is saved in app storage whenever data or settings change. It stays on this phone; use manual export to transfer it to another phone.",english),color=Muted,fontSize=12.sp)
                            Text(autoBackupStatus,color=activeTheme.accent,fontSize=11.sp)
                            OutlinedButton(onClick={runCatching { writeAutomaticBackup(context); autoBackupStatus=ui("Backup automatik dikemas kini.","Automatic backup updated.",english) }},modifier=Modifier.fillMaxWidth()){Text(ui("BUAT BACKUP SEKARANG","BACK UP NOW",english))}
                            Button(onClick={exportBackup.launch("Kalendar-Malaysia-Backup.json")},modifier=Modifier.fillMaxWidth()){Text(ui("EKSPORT BACKUP MANUAL","EXPORT MANUAL BACKUP",english))}
                            OutlinedButton(onClick={importBackup.launch("application/json")},modifier=Modifier.fillMaxWidth()){Text(ui("RESTORE BACKUP","RESTORE BACKUP",english))}
                            OutlinedButton(onClick={exportSnapshot.launch("Kalendar-Malaysia-Snapshot-Pra-Restore.json")},enabled=snapshotAvailable,modifier=Modifier.fillMaxWidth()){Text(ui("EKSPORT SNAPSHOT PRA-RESTORE","EXPORT PRE-RESTORE SNAPSHOT",english))}
                            Divider()
                            Text(ui("Reset tetapan tidak memadam acara, lampiran atau rekod peribadi.","Reset does not delete events, attachments or personal records.",english),color=Muted,fontSize=12.sp)
                            OutlinedButton(onClick={showResetWarning=true},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.outlinedButtonColors(contentColor=Color(0xFFB42318))){Text(ui("KEMBALIKAN TETAPAN ASAL","RESET SETTINGS TO DEFAULT",english))}
                            Text(backupStatus,color=activeTheme.accent,fontSize=12.sp)
                        }
                    }
                }
            }
        }
    }
    if(showResetWarning) AlertDialog(
        onDismissRequest={showResetWarning=false},
        title={Text(ui("Amaran reset tetapan","Reset settings warning",english))},
        text={Text(ui("Tetapan negeri, bahasa, tema, zon solat, pilihan kalendar peranti dan peringatan akan dikembalikan kepada asal. Acara, lampiran dan rekod peribadi dikekalkan. Backup automatik dibuat sebelum reset. Teruskan?","State, language, theme, prayer zone, device calendar selection and reminder preferences will return to defaults. Events, attachments and personal records are preserved. An automatic backup is made before reset. Continue?",english))},
        confirmButton={TextButton(onClick={showResetWarning=false;resetPhrase="";showResetConfirm=true}){Text(ui("TERUSKAN","CONTINUE",english))}},
        dismissButton={TextButton(onClick={showResetWarning=false}){Text(ui("BATAL","CANCEL",english))}}
    )
    if(showResetConfirm) AlertDialog(
        onDismissRequest={showResetConfirm=false;resetPhrase=""},
        title={Text(ui("Pengesahan kedua","Second confirmation",english))},
        text={Column { Text(ui("Taip RESET TETAPAN dengan tepat untuk meneruskan.","Type RESET TETAPAN exactly to continue.",english)); OutlinedTextField(value=resetPhrase,onValueChange={resetPhrase=it},label={Text("RESET TETAPAN")},singleLine=true) }},
        confirmButton={TextButton(enabled=resetPhrase=="RESET TETAPAN",onClick={
            runCatching {
                writeAutomaticBackup(context)
                check(context.getSharedPreferences("calendar",0).edit().putString("state","Semua Negeri").putBoolean("english",false).putString("theme_id","jalur").putInt("private_salary_day",25).putLong("device_calendar_id",-1L).commit())
                check(context.getSharedPreferences("calendar_prayer",0).edit().putString("zone","SGR01").commit())
                check(reminderPrefs.edit().putBoolean("enabled",true).putBoolean("sound",true).putBoolean("vibration",true).putBoolean("celebrations",true).commit())
                state="Semua Negeri";english=false;themeId="jalur";salaryDay="25";selectedDeviceCalendarId=-1L;prayerZone="SGR01"
                remindersEnabled=true;reminderSoundEnabled=true;reminderVibrationEnabled=true;celebrationMessagesEnabled=true
                ReminderScheduler.rescheduleAll(context)
                expandedSettingsSection="Kalendar & Cuti"
                backupStatus="Tetapan asal dipulihkan. Semua acara dan rekod dikekalkan."
            }.onFailure { backupStatus="Reset gagal: ${it.message}" }
            showResetConfirm=false;resetPhrase=""
        }){Text(ui("SAHKAN RESET","CONFIRM RESET",english))}},
        dismissButton={TextButton(onClick={showResetConfirm=false;resetPhrase=""}){Text(ui("BATAL","CANCEL",english))}}
    )
    if(showAdd) AlertDialog(onDismissRequest={showAdd=false},title={Text(if(editingEventId!=null) ui("Edit acara","Edit event",english) else ui("Acara baharu","New event",english))},text={
        Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            var categoryMenu by remember { mutableStateOf(false) }
            Text(ui("Kategori acara","Event category",english),color=Muted,fontSize=12.sp)
            Box {
                OutlinedButton(onClick={categoryMenu=true},modifier=Modifier.fillMaxWidth()) { Text(eventCategoryLabel(eventCategory,english),modifier=Modifier.weight(1f)); Text("▾") }
                DropdownMenu(expanded=categoryMenu,onDismissRequest={categoryMenu=false}) {
                    listOf("birthday","wedding_invitation","wedding","anniversary","engagement","graduation","work","house","business","meeting","appointment","travel","other").forEach { key ->
                        DropdownMenuItem(text={Text(eventCategoryLabel(key,english))},onClick={eventCategory=key;categoryMenu=false})
                    }
                }
            }
            if(eventCategory=="wedding_invitation") {
                OutlinedTextField(value=title,onValueChange={title=it},label={Text(ui("Nama pasangan","Couple names",english))},singleLine=true)
                Text(ui("Tarikh majlis","Ceremony date",english)+": $eventDate",color=Muted,modifier=Modifier.fillMaxWidth().clickable { val d=runCatching{LocalDate.parse(eventDate)}.getOrDefault(selected); android.app.DatePickerDialog(context,{_,y,m,day->eventDate=LocalDate.of(y,m+1,day).toString()},d.year,d.monthValue-1,d.dayOfMonth).show() }.padding(vertical=6.dp))
                OutlinedTextField(value=weddingVenue,onValueChange={weddingVenue=it},label={Text(ui("Tempat / alamat majlis","Venue / address",english))})
                Text(ui("Lampirkan kad jemputan jika ada.","Attach the invitation card if available.",english),color=Muted,fontSize=11.sp)
            } else if(isAnnualEventCategory(eventCategory)) {
                Text(ui(if(eventCategory=="birthday") "Tarikh lahir asal" else "Tarikh asal / tarikh bermula",if(eventCategory=="birthday") "Original birth date" else "Original / start date",english)+if(birthDate.isBlank()) ui(" (pilih tarikh)"," (select date)",english) else ": $birthDate",color=Muted,modifier=Modifier.fillMaxWidth().clickable {
                    val initial=runCatching{LocalDate.parse(birthDate)}.getOrDefault(LocalDate.now())
                    android.app.DatePickerDialog(context,{_,y,m,d->
                        val origin=LocalDate.of(y,m+1,d);birthDate=origin.toString();eventDate=nextAnnualOccurrence(origin,LocalDate.now()).toString()
                    },initial.year,initial.monthValue-1,initial.dayOfMonth).show()
                }.padding(vertical=6.dp))
                runCatching{LocalDate.parse(birthDate)}.getOrNull()?.let { origin ->
                    val years=java.time.Period.between(origin,LocalDate.now()).years.coerceAtLeast(0)
                    if(eventCategory=="birthday") Text(ui("Umur sekarang: $years tahun","Current age: $years years",english),color=Teal,fontWeight=FontWeight.Bold)
                    else {
                        val anniversaryNo=annualOccurrenceNumber(origin,nextAnnualOccurrence(origin,LocalDate.now()))
                        Text(ui("Ulang tahun ke-$anniversaryNo pada ${nextAnnualOccurrence(origin,LocalDate.now())}","Anniversary #$anniversaryNo on ${nextAnnualOccurrence(origin,LocalDate.now())}",english),color=Teal,fontWeight=FontWeight.Bold)
                    }
                }
                Text(ui("Peringatan akan berulang setiap tahun secara automatik.","Reminder repeats automatically every year.",english),color=Muted,fontSize=11.sp)
            } else {
                Text(ui("Tarikh acara","Event date",english)+": $eventDate",color=Muted,modifier=Modifier.fillMaxWidth().clickable { val d=runCatching{LocalDate.parse(eventDate)}.getOrDefault(selected); android.app.DatePickerDialog(context,{_,y,m,day->eventDate=LocalDate.of(y,m+1,day).toString()},d.year,d.monthValue-1,d.dayOfMonth).show() }.padding(vertical=6.dp))
            }
            OutlinedTextField(value=eventTime,onValueChange={v->eventTime=v.filter{it.isDigit()||it.toString()==":"}.take(5)},label={Text(ui("Masa (HH:mm)","Time (HH:mm)",english))},singleLine=true)
            if(eventCategory!="wedding_invitation") OutlinedTextField(value=title,onValueChange={title=it},label={Text(ui("Nama acara","Event name",english))},singleLine=true)
            OutlinedTextField(value=note,onValueChange={note=it},label={Text(ui("Catatan (pilihan)","Notes (optional)",english))})
            if(eventFormError.isNotBlank()) Text(eventFormError,color=Color(0xFFB3261E),fontSize=12.sp,fontWeight=FontWeight.SemiBold)
            Text(ui("Lampiran (gambar / PDF / fail)","Attachments (images / PDF / files)",english),color=Muted,fontSize=12.sp)
            OutlinedButton(onClick={attachmentPicker.launch(arrayOf("image/*","application/pdf","*/*"))},modifier=Modifier.fillMaxWidth()) { Icon(Icons.Default.AttachFile,null); Spacer(Modifier.width(6.dp)); Text(ui("Tambah gambar atau fail","Add image or file",english)) }
            eventAttachments.forEachIndexed { index, uri -> Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth()) { Icon(Icons.Default.InsertDriveFile,null,tint=Teal); Text(uri.substringAfterLast("/").take(36),modifier=Modifier.weight(1f),fontSize=11.sp,color=Ink,maxLines=1); TextButton(onClick={eventAttachments=eventAttachments.filterIndexed { i,_ -> i!=index }}) { Text(ui("Buang","Remove",english)) } } }
        }
    },confirmButton={TextButton(onClick={
        val parsedDate=runCatching{LocalDate.parse(eventDate)}.getOrNull()
        val parsedBirth=if(isAnnualEventCategory(eventCategory)) runCatching{LocalDate.parse(birthDate)}.getOrNull() else LocalDate.now()
        val validTime=eventTime.matches(Regex("(?:[01]\\d|2[0-3]):[0-5]\\d"))
        eventFormError=when {
            title.isBlank() -> ui("Masukkan nama acara / nama pasangan terlebih dahulu.","Enter an event or couple name first.",english)
            eventCategory=="wedding_invitation" && weddingVenue.isBlank() -> ui("Masukkan tempat majlis perkahwinan.","Enter the wedding venue.",english)
            parsedDate==null -> ui("Tarikh acara tidak sah. Sila pilih tarikh semula.","Invalid event date. Please select the date again.",english)
            parsedBirth==null -> ui("Sila pilih tarikh asal untuk acara tahunan.","Select the original date for this annual event.",english)
            !validTime -> ui("Masa tidak sah. Gunakan format HH:mm (00:00–23:59).","Invalid time. Use HH:mm (00:00–23:59).",english)
            else -> ""
        }
        if(eventFormError.isBlank()) runCatching {
            val existing=editingEventId?.let { id -> events.firstOrNull { it.id==id } }
            val storedNote=if(eventCategory=="wedding_invitation") "Tempat: ${weddingVenue.trim()}"+if(note.isBlank()) "" else "\n${note.trim()}" else note.trim()
            val item=CalendarEvent(existing?.id ?: System.currentTimeMillis(),parsedDate.toString(),title.trim(),storedNote,eventTime,eventCategory,if(isAnnualEventCategory(eventCategory)) birthDate else "",eventAttachments)
            val updated=if(existing==null) events+item else events.map { if(it.id==existing.id) item else it }
            saveEvents(context,updated)
            events=updated
            ReminderScheduler.schedule(context,item.id,item.date,item.time,item.title,item.note)
            if(eventCategory=="wedding_invitation" && existing==null) pendingWeddingAnniversary=item
            showAdd=false;editingEventId=null;eventAttachments=emptyList();eventFormError="";weddingVenue=""
        }.onFailure { eventFormError=ui("Gagal menyimpan acara: ${it.message ?: "ralat tidak diketahui"}","Could not save event: ${it.message ?: "unknown error"}",english) }
    }){Text(ui("Simpan","Save",english))}},dismissButton={TextButton(onClick={showAdd=false;editingEventId=null;eventAttachments=emptyList();eventFormError=""}){Text(ui("Batal","Cancel",english))}})
    pendingWeddingAnniversary?.let { invitation ->
        AlertDialog(
            onDismissRequest={ pendingWeddingAnniversary=null },
            title={Text(ui("Peringatan ulang tahun perkahwinan?","Wedding anniversary reminder?",english))},
            text={Text(ui("Adakah anda mahu tambah acara ulang tahun perkahwinan berulang setiap tahun untuk ${invitation.title}? Jemputan asal akan kekal berasingan.","Would you like to add a separate annual wedding anniversary reminder for ${invitation.title}? The original invitation will remain unchanged.",english))},
            confirmButton={TextButton(onClick={
                runCatching {
                    val origin=LocalDate.parse(invitation.date)
                    val annual=CalendarEvent(System.currentTimeMillis()+1, nextAnnualOccurrence(origin,LocalDate.now()).toString(), invitation.title, ui("Peringatan tahunan • berdasarkan jemputan asal ${invitation.date}","Annual reminder • based on original invitation ${invitation.date}",english), invitation.time,"wedding",origin.toString(),emptyList())
                    val updated=events+annual
                    saveEvents(context,updated);events=updated
                    ReminderScheduler.schedule(context,annual.id,annual.date,annual.time,annual.title,annual.note)
                }.onFailure { eventFormError=ui("Gagal membuat peringatan tahunan: ${it.message}","Could not create annual reminder: ${it.message}",english) }
                pendingWeddingAnniversary=null
            }){Text(ui("Ya, tambah","Yes, add",english))}},
            dismissButton={TextButton(onClick={pendingWeddingAnniversary=null}){Text(ui("Tidak","No",english))}}
        )
    }
    if(showStates) AlertDialog(onDismissRequest={showStates=false},title={Text(ui("Pilih negeri","Choose state",english))},text={
        LazyColumn(Modifier.heightIn(max=360.dp)){items(states){s->Text(s,Modifier.fillMaxWidth().clickable{state=s;context.getSharedPreferences("calendar",0).edit().putString("state",s).apply();showStates=false}.padding(10.dp),color=Ink)}}},
        confirmButton={TextButton(onClick={showStates=false}){Text(ui("Tutup","Close",english))}})
}

private fun isAnnualEventCategory(category:String):Boolean = category in setOf("birthday","wedding","anniversary","engagement","graduation","work","house","business")
private fun eventCategoryLabel(category:String,english:Boolean=false):String = when(category) {
    "birthday" -> if(english) "🎂 Birthday" else "🎂 Hari Lahir"
    "wedding_invitation" -> if(english) "💌 Wedding invitation" else "💌 Jemputan Perkahwinan"
    "wedding" -> if(english) "💍 Wedding anniversary" else "💍 Ulang Tahun Perkahwinan"
    "anniversary" -> if(english) "🎉 Anniversary" else "🎉 Ulang Tahun Istimewa"
    "engagement" -> if(english) "💞 Engagement anniversary" else "💞 Ulang Tahun Pertunangan"
    "graduation" -> if(english) "🎓 Graduation anniversary" else "🎓 Ulang Tahun Konvokesyen"
    "work" -> if(english) "💼 Work anniversary" else "💼 Ulang Tahun Perkhidmatan"
    "house" -> if(english) "🏡 Home anniversary" else "🏡 Ulang Tahun Masuk Rumah"
    "business" -> if(english) "🏢 Business anniversary" else "🏢 Ulang Tahun Perniagaan"
    "meeting" -> if(english) "🤝 Meeting" else "🤝 Mesyuarat"
    "appointment" -> if(english) "🩺 Appointment" else "🩺 Temujanji"
    "travel" -> if(english) "✈️ Travel" else "✈️ Perjalanan"
    else -> if(english) "📌 Other" else "📌 Lain-lain"
}
private fun prayerAreaDisplay(zone:String,english:Boolean):String {
    val area=prayerAreaName(zone)
    return if(!english) area else area.replace(" dan "," and ").replace("Pulau ","Island ").replace("Gunung ","Mount ").replace("kawasan berkaitan","surrounding areas").replace("Kuala Lumpur dan Putrajaya","Kuala Lumpur and Putrajaya")
}
private fun stateNameEnglish(state:String):String = when(state) {
    "Semua Negeri" -> "All states"
    "Negeri Sembilan" -> "Negeri Sembilan"
    "Pulau Pinang" -> "Penang"
    "Perak" -> "Perak"
    "Perlis" -> "Perlis"
    "Kedah" -> "Kedah"
    "Kelantan" -> "Kelantan"
    "Terengganu" -> "Terengganu"
    "Pahang" -> "Pahang"
    "Selangor" -> "Selangor"
    "Johor" -> "Johor"
    "Melaka" -> "Melaka"
    "Sabah" -> "Sabah"
    "Sarawak" -> "Sarawak"
    "W.P. Kuala Lumpur" -> "Kuala Lumpur"
    "W.P. Labuan" -> "Labuan"
    "W.P. Putrajaya" -> "Putrajaya"
    else -> state
}
private fun nextAnnualOccurrence(origin:LocalDate,today:LocalDate):LocalDate {
    fun dateFor(year:Int):LocalDate = runCatching { LocalDate.of(year,origin.monthValue,origin.dayOfMonth) }.getOrElse { LocalDate.of(year,2,28) }
    val current=dateFor(today.year)
    return if(current.isBefore(today)) dateFor(today.year+1) else current
}
private fun annualOccurrenceNumber(origin:LocalDate,occurrence:LocalDate):Int = (occurrence.year-origin.year).coerceAtLeast(0)
private fun nextBirthday(birth:LocalDate,today:LocalDate):LocalDate = nextAnnualOccurrence(birth,today)

private fun holidayAppliesToState(h: JSONObject, state: String): Boolean {
    val applicable = h.optJSONArray("states")
    if (applicable != null) {
        if (state == "Semua Negeri" || state == "Persekutuan") return true
        return (0 until applicable.length()).any { applicable.optString(it) == state }
    }
    val scope = h.optString("scope")
    return scope.contains("Persekutuan", true) || (state != "Persekutuan" && scope.contains(state, true))
}
private fun selectedHolidaysForMonth(holidays: List<JSONObject>, state: String): List<JSONObject> =
    holidays.filter { holidayAppliesToState(it, state) }


@Composable
private fun SettingsAccordionSection(
    title:String,
    summary:String,
    expanded:Boolean,
    onToggle:()->Unit,
    content:@Composable ColumnScope.()->Unit
) {
    Card(shape=RoundedCornerShape(20.dp),modifier=Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=MalaysiaSurface),elevation=CardDefaults.cardElevation(defaultElevation=1.dp)) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().clickable(onClick=onToggle).padding(horizontal=17.dp,vertical=16.dp),
                verticalAlignment=Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                    Text(title,color=MalaysiaBlue,fontWeight=FontWeight.Bold,fontSize=15.sp)
                    Text(summary,color=Muted,fontSize=12.sp,lineHeight=18.sp)
                }
                Text(if(expanded) "−" else "+",color=Teal,fontSize=22.sp,fontWeight=FontWeight.Bold)
            }
            if(expanded) {
                Divider()
                Column(Modifier.fillMaxWidth().padding(horizontal=17.dp,vertical=16.dp),verticalArrangement=Arrangement.spacedBy(10.dp),content=content)
            }
        }
    }
}

@Composable
private fun CalendarGrid(month:YearMonth,selected:LocalDate,events:List<CalendarEvent>,holidays:List<JSONObject>,schoolBreaks:List<Pair<String,JSONArray>>,gridHeight: androidx.compose.ui.unit.Dp = 280.dp,english:Boolean = false,dayTextColor:Color = Ink,selectedColor:Color = Teal,state:String = "Semua Negeri",onSelect:(LocalDate)->Unit) {
    val offset=month.atDay(1).dayOfWeek.value%7
    val days=(0 until offset).map< Int,LocalDate?>{null}+(1..month.lengthOfMonth()).map{month.atDay(it)}
    Column {
        Row(Modifier.fillMaxWidth()){(if (english) listOf("S","M","T","W","T","F","S") else listOf("A","I","S","R","K","J","S")).forEach{Text(it,Modifier.weight(1f),textAlign=TextAlign.Center,color=Muted,fontSize=11.sp,fontWeight=FontWeight.Bold)}}
        LazyVerticalGrid(columns=GridCells.Fixed(7),modifier=Modifier.fillMaxWidth().height(gridHeight),userScrollEnabled=false) {
            gridItems(days){date->Box(Modifier.height(gridHeight / 6),contentAlignment=Alignment.Center){
                if(date!=null) {
                    val hasEvent=events.any{it.date==date.toString()}
                    val activeSchoolGroups = schoolBreaks.filter { (_, period) ->
                        date.toString() >= period.optString(0) && date.toString() <= period.optString(1)
                    }.map { it.first }.toMutableSet()
                    holidays.filter { it.optString("date")==date.toString() }.forEach { holiday ->
                        when (holiday.optString("type")) {
                            "school_holiday_A" -> activeSchoolGroups.add("A")
                            "school_holiday_B" -> activeSchoolGroups.add("B")
                        }
                    }
                    val dualGroupHoliday = activeSchoolGroups.contains("A") && activeSchoolGroups.contains("B")
                    val schoolColor = when {
                        activeSchoolGroups.contains("A") -> GroupAColor
                        activeSchoolGroups.contains("B") -> GroupBColor
                        else -> Color.Transparent
                    }
                    val cellModifier = Modifier.size(46.dp).then(
                        if (date != selected && dualGroupHoliday) Modifier.drawBehind {
                            drawArc(GroupAColor, startAngle=-90f, sweepAngle=180f, useCenter=true)
                            drawArc(GroupBColor, startAngle=90f, sweepAngle=180f, useCenter=true)
                        } else Modifier.background(
                            if (date==selected) selectedColor
                            else if (activeSchoolGroups.isNotEmpty()) schoolColor
                            else if (date==LocalDate.now()) Color(0xFFDDF4F1)
                            else if (date.dayOfWeek==java.time.DayOfWeek.SATURDAY || (date.dayOfWeek==java.time.DayOfWeek.SUNDAY && !hasFridayWeekend(state))) WeekendColor
                            else if (date.dayOfWeek==java.time.DayOfWeek.FRIDAY && hasFridayWeekend(state)) FridayWeekendColor
                            else Color.Transparent,
                            CircleShape
                        )
                    ).clickable{onSelect(date)}
                    Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center,modifier=cellModifier) {
                        Text(date.dayOfMonth.toString(),color=if(date==selected)Color.White else dayTextColor,fontSize=16.sp,fontWeight=if(date==selected||date==LocalDate.now())FontWeight.Bold else FontWeight.Medium)
                        Text(hijriDayLabel(date),color=if(date==selected)Color.White else if(dayTextColor == Color(0xFFF4F7FB)) Color(0xFFB8C7D8) else Muted,fontSize=9.sp,lineHeight=10.sp)
                        val holidayName = holidays.firstOrNull{it.optString("date")==date.toString()}?.optString("name")
                        if (holidayName != null) Text(celebrationIcon(holidayName),fontSize=8.sp,lineHeight=9.sp)
                        else if (hasEvent) Text("📌",fontSize=8.sp,lineHeight=9.sp)
                    }
                }
            }}
        }
        Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) { Text(ui("● Cuti umum","● Public holiday",english),color=Color(0xFFB7791F),fontSize=9.sp); Text(ui("● Acara sendiri","● Personal event",english),color=Teal,fontSize=9.sp) }
            Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) { Text(ui("● Cuti sekolah A","● School holiday A",english),color=Color(0xFF9A5A00),fontSize=9.sp); Text(ui("● Cuti sekolah B","● School holiday B",english),color=Color(0xFF245A9B),fontSize=9.sp) }
            Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) { Text(ui("● Sabtu & Ahad","● Saturday & Sunday",english),color=Color(0xFFBE3345),fontSize=9.sp); if(hasFridayWeekend(state)) Text(ui("● Jumaat (hujung minggu negeri ini)","● Friday (state weekend)",english),color=Color(0xFF245A9B),fontSize=9.sp) }
            if(state=="Semua Negeri") Text(ui("Jumaat turut ditanda untuk Kedah, Kelantan dan Terengganu apabila negeri dipilih.","Friday is also marked for Kedah, Kelantan and Terengganu when selected.",english),color=Muted,fontSize=9.sp)
        }
    }
}
private class ZoomableImageView(context:Context): ImageView(context) {
    private val imageMatrixValue=Matrix()
    private var scale=1f
    private var lastX=0f
    private var lastY=0f
    private val detector=ScaleGestureDetector(context,object:ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector:ScaleGestureDetector):Boolean {
            val next=(scale*detector.scaleFactor).coerceIn(1f,6f)
            val factor=next/scale
            imageMatrixValue.postScale(factor,factor,detector.focusX,detector.focusY)
            scale=next
            imageMatrix=imageMatrixValue
            return true
        }
    })
    init { scaleType=ScaleType.MATRIX; setBackgroundColor(android.graphics.Color.BLACK) }
    override fun onSizeChanged(w:Int,h:Int,oldw:Int,oldh:Int) { super.onSizeChanged(w,h,oldw,oldh); resetImageMatrix() }
    override fun setImageURI(uri:Uri?) { super.setImageURI(uri); post { resetImageMatrix() } }
    private fun resetImageMatrix() {
        val d=drawable ?: return
        if(width<=0 || height<=0 || d.intrinsicWidth<=0 || d.intrinsicHeight<=0) return
        val fit=minOf(width.toFloat()/d.intrinsicWidth,height.toFloat()/d.intrinsicHeight)
        scale=1f
        imageMatrixValue.reset()
        imageMatrixValue.setScale(fit,fit)
        imageMatrixValue.postTranslate((width-d.intrinsicWidth*fit)/2f,(height-d.intrinsicHeight*fit)/2f)
        imageMatrix=imageMatrixValue
    }
    override fun onTouchEvent(event:MotionEvent):Boolean {
        detector.onTouchEvent(event)
        when(event.actionMasked) {
            MotionEvent.ACTION_DOWN -> { lastX=event.x;lastY=event.y;return true }
            MotionEvent.ACTION_MOVE -> if(!detector.isInProgress && scale>1f) {
                val dx=event.x-lastX;val dy=event.y-lastY
                imageMatrixValue.postTranslate(dx,dy);imageMatrix=imageMatrixValue
            }
        }
        lastX=event.x;lastY=event.y
        return true
    }
}

@Composable
private fun EventCard(event:CalendarEvent,onDelete:()->Unit,onOpen:()->Unit,onEdit:()->Unit,english:Boolean=false) {
    var previewImage by remember { mutableStateOf<String?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    Card(
        modifier=Modifier.fillMaxWidth().padding(vertical=6.dp).clickable{onOpen()},
        shape=RoundedCornerShape(20.dp),
        colors=CardDefaults.cardColors(containerColor=activeTheme.surface),
        elevation=CardDefaults.cardElevation(defaultElevation=2.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(start=16.dp,end=10.dp,top=14.dp,bottom=14.dp)) {
            Row(verticalAlignment=Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(event.title,color=Ink,fontWeight=FontWeight.Bold,fontSize=17.sp,lineHeight=22.sp)
                    Spacer(Modifier.height(5.dp))
                    Text(eventCategoryLabel(event.category,english)+"  •  "+event.date+"  •  "+event.time,color=Teal,fontSize=11.sp,fontWeight=FontWeight.SemiBold,lineHeight=16.sp)
                }
                IconButton(onClick={
                    val shareText=buildString {
                        append(eventCategoryLabel(event.category,false)).append("\n")
                        append(event.title).append("\n")
                        append("Tarikh: ").append(event.date).append("\n")
                        append("Masa: ").append(event.time).append("\n")
                        if(event.note.isNotBlank()) append(event.note).append("\n")
                    }
                    val send=Intent(Intent.ACTION_SEND).apply { type="text/plain"; putExtra(Intent.EXTRA_TEXT,shareText) }
                    context.startActivity(Intent.createChooser(send,"Kongsi acara"))
                },modifier=Modifier.size(40.dp)){Icon(Icons.Default.Share,contentDescription=ui("Kongsi acara","Share event",english),tint=Teal)}
            }
            if(isAnnualEventCategory(event.category) && event.birthDate.isNotBlank()) {
                val origin=runCatching{LocalDate.parse(event.birthDate)}.getOrNull()
                if(origin!=null) {
                    val years=java.time.Period.between(origin,LocalDate.now()).years.coerceAtLeast(0)
                    val anniversaryNo=annualOccurrenceNumber(origin,nextAnnualOccurrence(origin,LocalDate.now()))
                    val detail=if(event.category=="birthday") ui("Umur: $years tahun","Age: $years years",english) else ui("Ulang tahun ke-$anniversaryNo","Anniversary #$anniversaryNo",english)
                    Text(ui("Tarikh asal: ${origin.format(DateTimeFormatter.ofPattern("dd MMM yyyy",Locale("ms","MY")))} • $detail","Original date: ${origin.format(DateTimeFormatter.ofPattern("dd MMM yyyy",Locale.ENGLISH))} • $detail",english),color=Muted,fontSize=11.sp,modifier=Modifier.padding(top=5.dp))
                }
            }
            if(event.note.isNotBlank()) Text(event.note,color=Muted,fontSize=12.sp,lineHeight=17.sp,modifier=Modifier.padding(top=7.dp))
            val imageAttachments = event.attachments.filter { attachment ->
                runCatching { context.contentResolver.getType(Uri.parse(attachment))?.startsWith("image/") == true }.getOrDefault(false)
            }
            if(imageAttachments.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().padding(top=10.dp).horizontalScroll(androidx.compose.foundation.rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    imageAttachments.take(4).forEach { attachment ->
                        AndroidView(
                            factory={ viewContext -> ImageView(viewContext).apply { scaleType=ImageView.ScaleType.CENTER_CROP; clipToOutline=true } },
                            update={ imageView -> runCatching { imageView.setImageURI(Uri.parse(attachment)) }.onFailure { imageView.setImageDrawable(null) } },
                            modifier=Modifier.size(76.dp).background(Color(0xFFE7EDF2),RoundedCornerShape(12.dp)).clickable { previewImage=attachment }
                        )
                    }
                    if(imageAttachments.size>4) Text("+${imageAttachments.size-4}",color=Muted,fontSize=12.sp,modifier=Modifier.align(Alignment.CenterVertically))
                }
            }
            if(event.attachments.isNotEmpty()) Text("📎 "+ui("${event.attachments.size} lampiran","${event.attachments.size} attachment(s)",english),color=Muted,fontSize=11.sp,modifier=Modifier.padding(top=6.dp))
            Row(Modifier.fillMaxWidth().padding(top=6.dp),horizontalArrangement=Arrangement.End,verticalAlignment=Alignment.CenterVertically) {
                TextButton(onClick=onEdit){Icon(Icons.Default.Edit,null,tint=Teal,modifier=Modifier.size(18.dp));Spacer(Modifier.width(4.dp));Text(ui("Edit","Edit",english),fontSize=12.sp)}
                TextButton(onClick=onDelete){Icon(Icons.Default.Delete,null,tint=Muted,modifier=Modifier.size(18.dp));Spacer(Modifier.width(4.dp));Text(ui("Padam","Delete",english),fontSize=12.sp,color=Muted)}
            }
        }
    }
    previewImage?.let { uri ->
        androidx.compose.ui.window.Dialog(onDismissRequest={previewImage=null},properties=androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth=false)) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                AndroidView(factory={ viewContext -> ZoomableImageView(viewContext) },update={ view -> view.setImageURI(Uri.parse(uri)) },modifier=Modifier.fillMaxSize())
                IconButton(onClick={previewImage=null},modifier=Modifier.align(Alignment.TopEnd).padding(12.dp)) { Icon(Icons.Default.Close,contentDescription=ui("Tutup gambar","Close image",english),tint=Color.White) }
                Text(ui("Cubit untuk zum • Seret untuk gerakkan","Pinch to zoom • Drag to pan",english),color=Color.White,fontSize=12.sp,modifier=Modifier.align(Alignment.BottomCenter).padding(16.dp))
            }
        }
    }
}
