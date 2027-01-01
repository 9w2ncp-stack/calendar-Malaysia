package my.calendar.malaysia

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class DeviceCalendar(val id: Long, val name: String, val account: String)

object DeviceCalendarSync {
    fun hasPermissions(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun calendars(context: Context): List<DeviceCalendar> {
        if (!hasPermissions(context)) return emptyList()
        val result = mutableListOf<DeviceCalendar>()
        val projection = arrayOf(CalendarContract.Calendars._ID, CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, CalendarContract.Calendars.ACCOUNT_NAME, CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL)
        context.contentResolver.query(CalendarContract.Calendars.CONTENT_URI, projection, null, null, CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)?.use { c ->
            while (c.moveToNext()) {
                val access = c.getInt(3)
                if (access >= CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR) result += DeviceCalendar(c.getLong(0), c.getString(1) ?: "Kalendar", c.getString(2) ?: "")
            }
        }
        return result
    }

    fun sync(context: Context, calendarId: Long, local: List<CalendarEvent>): Pair<List<CalendarEvent>, String> {
        check(hasPermissions(context)) { "Kebenaran kalendar belum diberikan." }
        val resolver = context.contentResolver
        val existing = mutableMapOf<Long, Long>()
        val imported = mutableListOf<CalendarEvent>()
        val projection = arrayOf(CalendarContract.Events._ID, CalendarContract.Events.TITLE, CalendarContract.Events.DESCRIPTION, CalendarContract.Events.DTSTART, CalendarContract.Events.DTEND, CalendarContract.Events.EVENT_TIMEZONE)
        val start = LocalDateTime.now().minusYears(1).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val end = LocalDateTime.now().plusYears(2).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        resolver.query(CalendarContract.Events.CONTENT_URI, projection, "${CalendarContract.Events.CALENDAR_ID}=? AND ${CalendarContract.Events.DTSTART}>=? AND ${CalendarContract.Events.DTSTART}<? AND ${CalendarContract.Events.DELETED}=0", arrayOf(calendarId.toString(), start.toString(), end.toString()), null)?.use { c ->
            while (c.moveToNext()) {
                val externalId = c.getLong(0); val title = c.getString(1) ?: ""; val description = c.getString(2) ?: ""
                val marker = Regex("\\[KMY:(\\d+)\\]").find(description)?.groupValues?.get(1)?.toLongOrNull()
                val localMatch = local.firstOrNull { it.id == marker }
                val dt = java.time.Instant.ofEpochMilli(c.getLong(3)).atZone(ZoneId.systemDefault()).toLocalDateTime()
                val endDt = java.time.Instant.ofEpochMilli(c.getLong(4)).atZone(ZoneId.systemDefault()).toLocalDateTime()
                val cleanNote = description.replace(Regex("\\[KMY:\\d+\\]"), "").trim()
                if (localMatch != null) {
                    existing[localMatch.id] = externalId
                    val values = ContentValues().apply { put(CalendarContract.Events.TITLE, localMatch.title); put(CalendarContract.Events.DESCRIPTION, (localMatch.note + "\\n" + Regex("\\\\[MMV:\\\\d+\\\\]").find(description)?.value.orEmpty() + "\\n[KMY:${localMatch.id}]").trim()); put(CalendarContract.Events.DTSTART, LocalDateTime.parse("${localMatch.date}T${localMatch.time}:00").atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()); put(CalendarContract.Events.DTEND, LocalDateTime.parse("${localMatch.date}T${localMatch.time}:00").plusHours(1).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()) }
                    resolver.update(CalendarContract.Events.CONTENT_URI.buildUpon().appendPath(externalId.toString()).build(), values, null, null)
                } else if (marker == null && title.isNotBlank()) {
                    imported += CalendarEvent(-externalId, dt.toLocalDate().toString(), title, cleanNote, dt.format(DateTimeFormatter.ofPattern("HH:mm")))
                }
            }
        }
        val merged = (local.filterNot { it.id < 0 } + imported).distinctBy { it.id }
        var exported = 0
        merged.filter { it.id > 0 && !existing.containsKey(it.id) }.forEach { item ->
            val dt = LocalDateTime.parse("${item.date}T${item.time}:00")
            val values = ContentValues().apply {
                put(CalendarContract.Events.CALENDAR_ID, calendarId); put(CalendarContract.Events.TITLE, item.title)
                put(CalendarContract.Events.DESCRIPTION, (item.note + "\\n[KMY:${item.id}]").trim())
                put(CalendarContract.Events.DTSTART, dt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
                put(CalendarContract.Events.DTEND, dt.plusHours(1).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
                put(CalendarContract.Events.EVENT_TIMEZONE, ZoneId.systemDefault().id)
            }
            if (resolver.insert(CalendarContract.Events.CONTENT_URI, values) != null) exported++
        }
        return merged to "Import ${imported.size}; eksport ${exported}; kemas kini ${existing.size}."
    }
}
