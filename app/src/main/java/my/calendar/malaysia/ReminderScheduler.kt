package my.calendar.malaysia

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import org.json.JSONArray
import java.time.LocalDateTime
import java.time.ZoneId

object ReminderScheduler {
    const val CHANNEL_ID = "calendar_event_reminders"

    fun schedule(context: Context, id: Long, date: String, time: String, title: String, note: String) {
        val trigger = runCatching {
            LocalDateTime.parse("${date}T${time}:00").atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }.getOrNull() ?: return
        val pending = pendingIntent(context, id, title, note)
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (trigger <= System.currentTimeMillis()) {
            alarm.cancel(pending)
            pending.cancel()
            return
        }
        // Prefer exact delivery when Android grants the special access.
        // Fall back to an inexact alarm rather than silently losing the reminder.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarm.canScheduleExactAlarms()) {
            alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        } else {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        }
        val prefs = context.getSharedPreferences("calendar_reminder_ledger", Context.MODE_PRIVATE)
        val ids = prefs.getStringSet("scheduled_ids", emptySet()).orEmpty().toMutableSet()
        ids.add(id.toString())
        prefs.edit().putStringSet("scheduled_ids", ids).apply()
    }

    private fun pendingIntent(context: Context, id: Long, title: String = "", note: String = ""): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("id", id); putExtra("title", title); putExtra("note", note)
        }
        return PendingIntent.getBroadcast(context, id.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun cancel(context: Context, id: Long) {
        val pending = pendingIntent(context, id)
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
        pending.cancel()
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(id.hashCode())
    }

    fun rescheduleAll(context: Context) {
        val raw = context.getSharedPreferences("calendar", Context.MODE_PRIVATE).getString("events", "[]") ?: "[]"
        runCatching {
            val rows = JSONArray(raw)
            val prefs = context.getSharedPreferences("calendar_reminder_ledger", Context.MODE_PRIVATE)
            val oldIds = prefs.getStringSet("scheduled_ids", emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()
            val activeIds = (0 until rows.length()).mapNotNull { index ->
                runCatching { rows.getJSONObject(index).getLong("id") }.getOrNull()
            }.toSet()
            for (i in 0 until rows.length()) {
                val item = rows.getJSONObject(i)
                schedule(context, item.getLong("id"), item.getString("date"),
                    item.optString("time", "09:00"), item.getString("title"), item.optString("note"))
            }
            // Cancel stale alarms for events previously scheduled but no longer present
            // only when their IDs are tracked in the scheduler ledger.
            (oldIds - activeIds).forEach { cancel(context, it) }
            prefs.edit().putStringSet("scheduled_ids", activeIds.map { it.toString() }.toSet()).apply()
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Peringatan acara", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Peringatan untuk acara yang disimpan dalam Kalendar Malaysia" }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.ensureChannel(context)
        val id = intent.getLongExtra("id", 0L)
        val title = intent.getStringExtra("title") ?: "Peringatan acara"
        val note = intent.getStringExtra("note").orEmpty()
        val openApp = PendingIntent.getActivity(context, id.hashCode(),
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(note.ifBlank { "Peringatan acara anda telah tiba." })
            .setStyle(NotificationCompat.BigTextStyle().bigText(note.ifBlank { "Peringatan acara anda telah tiba." }))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            manager.notify(id.hashCode(), notification)
        }
        val prefs = context.getSharedPreferences("calendar_reminder_ledger", Context.MODE_PRIVATE)
        val ids = prefs.getStringSet("scheduled_ids", emptySet()).orEmpty().toMutableSet()
        ids.remove(id.toString())
        prefs.edit().putStringSet("scheduled_ids", ids).apply()

        // Annual events retain their original date and roll the next reminder forward.
        runCatching {
            val store=context.getSharedPreferences("calendar",Context.MODE_PRIVATE)
            val rows=JSONArray(store.getString("events","[]") ?: "[]")
            for(index in 0 until rows.length()) {
                val item=rows.getJSONObject(index)
                if(item.optLong("id")!=id) continue
                val category=item.optString("category","other")
                val annual=category in setOf("birthday","wedding","anniversary","engagement","graduation","work","house","business")
                val origin=runCatching { java.time.LocalDate.parse(item.optString("birthDate")) }.getOrNull()
                if(annual && origin!=null) {
                    fun annualDate(year:Int)=runCatching { origin.withYear(year) }.getOrElse { java.time.LocalDate.of(year,2,28) }
                    val today=java.time.LocalDate.now()
                    var next=annualDate(today.year)
                    if(!next.isAfter(today)) next=annualDate(today.year+1)
                    item.put("date",next.toString())
                    store.edit().putString("events",rows.toString()).apply()
                    ReminderScheduler.schedule(context,id,next.toString(),item.optString("time","09:00"),item.optString("title","Peringatan acara"),item.optString("note"))
                }
                break
            }
        }
    }
}

class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            ReminderScheduler.rescheduleAll(context)
        }
    }
}