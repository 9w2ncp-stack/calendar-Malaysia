package my.calendar.malaysia

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume

object GpsZoneResolver {
    suspend fun detectZone(context: Context): String? {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val location = withTimeoutOrNull(18_000L) { currentLocation(manager) } ?: return null
        if (location.latitude !in -90.0..90.0 || location.longitude !in -180.0..180.0) return null
        return withContext(Dispatchers.IO) {
            val url = URL("https://solatcal.com/api/find?lat=${location.latitude}&lon=${location.longitude}")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (connection.responseCode !in 200..299) return@withContext null
                extractZone(JSONObject(connection.inputStream.bufferedReader().use { it.readText() }))
            } catch (_: Exception) {
                null
            } finally {
                connection.disconnect()
            }
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun currentLocation(manager: LocationManager): Location? {
        val providers = manager.getProviders(true)
        val recent = providers.mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
        if (recent != null && System.currentTimeMillis() - recent.time < 600_000L) return recent
        return suspendCancellableCoroutine { continuation ->
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    if (continuation.isActive) continuation.resume(location)
                    runCatching { manager.removeUpdates(this) }
                }
                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                override fun onProviderEnabled(provider: String) = Unit
                override fun onProviderDisabled(provider: String) = Unit
            }
            try {
                val provider = when {
                    providers.contains(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                    providers.contains(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                    else -> null
                }
                if (provider == null) continuation.resume(null)
                else manager.requestLocationUpdates(provider, 1000L, 0f, listener, Looper.getMainLooper())
                continuation.invokeOnCancellation { runCatching { manager.removeUpdates(listener) } }
            } catch (_: SecurityException) {
                if (continuation.isActive) continuation.resume(null)
            } catch (_: Exception) {
                if (continuation.isActive) continuation.resume(null)
            }
        }
    }

    private fun extractZone(root: JSONObject): String? {
        fun find(value: Any?): String? = when (value) {
            is String -> value.takeIf { it.matches(Regex("[A-Z]{3}0[1-9]")) }
            is JSONObject -> {
                val keys = value.keys()
                keys.asSequence().mapNotNull { find(value.opt(it)) }.firstOrNull()
            }
            is JSONArray -> (0 until value.length()).asSequence().mapNotNull { find(value.opt(it)) }.firstOrNull()
            else -> null
        }
        return find(root)
    }
}
