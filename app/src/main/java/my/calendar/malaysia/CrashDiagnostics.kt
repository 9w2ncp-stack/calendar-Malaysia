package my.calendar.malaysia

import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

object CrashDiagnostics {
    private const val FILE_NAME = "last_crash_report.txt"

    fun install(context: Context) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val writer = StringWriter()
                error.printStackTrace(PrintWriter(writer))
                val report = buildString {
                    appendLine("Kalendar Malaysia crash report")
                    appendLine("Thread: ${thread.name}")
                    appendLine("Time: ${java.time.Instant.now()}")
                    appendLine()
                    append(writer.toString())
                }
                File(appContext.filesDir, FILE_NAME).writeText(report)
            } catch (_: Exception) {
                // Preserve the original crash even if writing the report fails.
            }
            previous?.uncaughtException(thread, error)
        }
    }

    fun read(context: Context): String? = try {
        File(context.filesDir, FILE_NAME).takeIf { it.isFile && it.length() > 0L }?.readText()
    } catch (_: Exception) {
        null
    }

    fun clear(context: Context) {
        runCatching { File(context.filesDir, FILE_NAME).delete() }
    }
}