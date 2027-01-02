package my.calendar.malaysia

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import org.json.JSONArray
import java.time.LocalDateTime
import java.time.ZoneId

object ReminderScheduler {
    const val CHANNEL_ID = "calendar_event_celebrations_v2"

    fun schedule(context: Context, id: Long, date: String, time: String, title: String, note: String) {
        ensureChannel(context)
        val settings = context.getSharedPreferences("calendar_reminder_settings", Context.MODE_PRIVATE)
        if (!settings.getBoolean("enabled", true)) {
            cancel(context, id)
            return
        }
        val trigger = try {
            LocalDateTime.parse("${date}T${time}:00").atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        } catch (failure: Exception) {
            recordDiagnostic(context, "Jadual gagal: tarikh/masa tidak sah untuk $id (${failure.message})")
            throw IllegalArgumentException("Tarikh atau masa peringatan tidak sah.", failure)
        }
        val pending = pendingIntent(context, id, title, note)
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (trigger <= System.currentTimeMillis()) {
            alarm.cancel(pending)
            pending.cancel()
            recordDiagnostic(context, "Tidak dijadualkan: masa acara telah berlalu untuk $id")
            return
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarm.canScheduleExactAlarms()) {
                alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            } else {
                alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            }
        } catch (failure: Exception) {
            recordDiagnostic(context, "Alarm gagal dijadualkan untuk $id: ${failure.message}")
            throw failure
        }
        val prefs = context.getSharedPreferences("calendar_reminder_ledger", Context.MODE_PRIVATE)
        val ids = prefs.getStringSet("scheduled_ids", emptySet()).orEmpty().toMutableSet()
        ids.add(id.toString())
        prefs.edit().putStringSet("scheduled_ids", ids).putLong("next_$id", trigger).apply()
        recordDiagnostic(context, "Alarm berjaya dijadualkan: $id pada $date $time")
    }

    private fun recordDiagnostic(context: Context, message: String) {
        val prefs = context.getSharedPreferences("calendar_reminder_ledger", Context.MODE_PRIVATE)
        val previous = prefs.getString("diagnostics", "").orEmpty().split("\n").filter { it.isNotBlank() }.takeLast(39)
        prefs.edit().putString("diagnostics", (previous + "${System.currentTimeMillis()}|$message").joinToString("\n")).apply()
    }

    fun diagnostics(context: Context): String =
        context.getSharedPreferences("calendar_reminder_ledger", Context.MODE_PRIVATE).getString("diagnostics", "").orEmpty()

    fun sendTestNotification(context: Context) {
        ensureChannel(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            throw SecurityException("Kebenaran notifikasi belum diberikan.")
        }
        val notification = NotificationCompat.Builder(context, channelId(context))
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Ujian Kalendar Malaysia")
            .setContentText("Notifikasi ujian berjaya dihantar.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        manager.notify(987654, notification)
        recordDiagnostic(context, "Notifikasi ujian dihantar terus")
    }

    fun scheduleTestAlarm(context: Context, delayMillis: Long = 60_000L) {
        ensureChannel(context)
        val intent = Intent(context, ReminderReceiver::class.java).putExtra("test_alarm", true)
        val pending = PendingIntent.getBroadcast(context, 987655, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val trigger = System.currentTimeMillis() + delayMillis
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarm.canScheduleExactAlarms()) {
            alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        } else {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        }
        recordDiagnostic(context, "Alarm ujian didaftarkan untuk ${java.time.Instant.ofEpochMilli(trigger)}")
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
            recordDiagnostic(context, "Penjadualan semula selesai: ${activeIds.size} acara")
        }.onFailure { failure ->
            recordDiagnostic(context, "Penjadualan semula gagal: ${failure.message}")
        }
    }

    fun channelId(context: Context): String {
        val settings = context.getSharedPreferences("calendar_reminder_settings", Context.MODE_PRIVATE)
        return CHANNEL_ID + (if (settings.getBoolean("sound", true)) "_sound" else "_silent") +
            (if (settings.getBoolean("vibration", true)) "_vibrate" else "_still")
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val settings = context.getSharedPreferences("calendar_reminder_settings", Context.MODE_PRIVATE)
            val sound = settings.getBoolean("sound", true)
            val vibration = settings.getBoolean("vibration", true)
            val channel = NotificationChannel(channelId(context), "Peringatan & kejutan acara", NotificationManager.IMPORTANCE_HIGH)
                .apply {
                    description = "Tetapan bunyi dan getaran peringatan Kalendar Malaysia"
                    setSound(if (sound) RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) else null,
                        if (sound) AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build() else null)
                    enableVibration(vibration)
                    vibrationPattern = if (vibration) longArrayOf(0, 250, 120, 250) else null
                }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.ensureChannel(context)
        if (intent.getBooleanExtra("test_alarm", false)) {
            runCatching { ReminderScheduler.sendTestNotification(context) }
            return
        }
        val id = intent.getLongExtra("id", 0L)
        context.getSharedPreferences("calendar_reminder_ledger", Context.MODE_PRIVATE).edit()
            .putString("last_delivery", "${System.currentTimeMillis()}|$id").apply()
        val title = intent.getStringExtra("title") ?: "Peringatan acara"
        val note = intent.getStringExtra("note").orEmpty()
        var category = "other"
        var years = 0
        runCatching {
            val rows = JSONArray(context.getSharedPreferences("calendar", Context.MODE_PRIVATE).getString("events", "[]") ?: "[]")
            for (i in 0 until rows.length()) {
                val row = rows.getJSONObject(i)
                if (row.optLong("id") == id) {
                    category = row.optString("category", "other")
                    val origin = java.time.LocalDate.parse(row.optString("birthDate"))
                    years = java.time.Period.between(origin, java.time.LocalDate.now()).years.coerceAtLeast(0)
                    break
                }
            }
        }
        val celebrationsEnabled = context.getSharedPreferences("calendar_reminder_settings", Context.MODE_PRIVATE).getBoolean("celebrations", true)
        val celebration = if (celebrationsEnabled) when (category) {
            "birthday" -> "🎂 Selamat Hari Lahir! Semoga panjang umur, sihat selalu dan dimurahkan rezeki."
            "wedding" -> "💍 Selamat ulang tahun perkahwinan! Semoga kasih sayang kekal mekar dan bahagia hingga ke syurga."
            "anniversary" -> "🎉 Selamat ulang tahun istimewa! Semoga hari ini membawa kenangan manis dan kebahagiaan."
            "engagement" -> "💞 Selamat ulang tahun pertunangan! Semoga segala urusan menuju hari bahagia dipermudahkan."
            "graduation" -> "🎓 Selamat ulang tahun kejayaan! Semoga terus maju dan berjaya."
            "work" -> "💼 Selamat ulang tahun perkhidmatan! Terima kasih atas dedikasi dan usaha anda."
            "house" -> "🏡 Selamat ulang tahun di rumah tersayang! Semoga sentiasa dipenuhi ketenangan dan kebahagiaan."
            "business" -> "🏢 Selamat ulang tahun perniagaan! Semoga terus berkembang dan maju jaya."
            else -> "🎊 Hari istimewa anda telah tiba!"
        } else ""
        val message = if (celebrationsEnabled && category == "birthday" && years > 0) "$celebration Hari ini genap $years tahun." else celebration
        val openApp = PendingIntent.getActivity(context, id.hashCode(),
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, ReminderScheduler.channelId(context))
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(if (category in setOf("birthday","wedding","anniversary","engagement","graduation","work","house","business")) title else "Peringatan: $title")
            .setContentText(if (celebrationsEnabled && category in setOf("birthday","wedding","anniversary","engagement","graduation","work","house","business")) message else note.ifBlank { "Peringatan acara anda telah tiba." })
            .setStyle(NotificationCompat.BigTextStyle().bigText(if (celebrationsEnabled && category in setOf("birthday","wedding","anniversary","engagement","graduation","work","house","business")) message + if(note.isBlank()) "" else "\n$note" else note.ifBlank { "Peringatan acara anda telah tiba." }))
            .setDefaults(if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) (if (context.getSharedPreferences("calendar_reminder_settings", Context.MODE_PRIVATE).getBoolean("sound", true)) NotificationCompat.DEFAULT_SOUND else 0) or (if (context.getSharedPreferences("calendar_reminder_settings", Context.MODE_PRIVATE).getBoolean("vibration", true)) NotificationCompat.DEFAULT_VIBRATE else 0) else 0)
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