package my.calendar.malaysia

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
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
import java.util.Locale
import kotlin.coroutines.resume

object GpsZoneResolver {
    suspend fun detectZone(context: Context): String? {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val location = withTimeoutOrNull(18_000L) { currentLocation(manager) } ?: return null
        if (location.latitude !in -90.0..90.0 || location.longitude !in -180.0..180.0) return null

        // Selangor changed from three JAKIM zones to nine district-specific schedules
        // on 1 January 2027. Resolve the administrative district first; never accept
        // a nearby Federal Territory result as a substitute for a Selangor district.
        val districtZone = resolveSelangorDistrict(context, location)
        if (districtZone != null) return districtZone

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
                extractLegacyZone(JSONObject(connection.inputStream.bufferedReader().use { it.readText() }))
            } catch (_: Exception) {
                null
            } finally {
                connection.disconnect()
            }
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun resolveSelangorDistrict(context: Context, location: Location): String? = withContext(Dispatchers.IO) {
        try {
            if (!Geocoder.isPresent()) return@withContext null
            val addresses = Geocoder(context, Locale("ms", "MY"))
                .getFromLocation(location.latitude, location.longitude, 5).orEmpty()
            val selangorAddress = addresses.firstOrNull {
                (it.adminArea.orEmpty().contains("Selangor", true) ||
                    it.adminArea.orEmpty().contains("Selangor Darul Ehsan", true)) &&
                    it.countryCode.equals("MY", true)
            } ?: return@withContext null
            val district = listOf(selangorAddress.subAdminArea, selangorAddress.locality, selangorAddress.subLocality)
                .filterNotNull().joinToString(" ").lowercase(Locale.ROOT)
            when {
                "sepang" in district || "desa pinggiran putra" in district || "putra perdana" in district ||
                    "dengkil" in district || "cyberjaya" in district -> "SGR05"
                "petaling" in district || "shah alam" in district -> "SGR03"
                "gombak" in district -> "SGR02"
                "hulu langat" in district || "cheras" in district || "kajang" in district -> "SGR04"
                "hulu selangor" in district -> "SGR01"
                "sabak bernam" in district -> "SGR06"
                "kuala selangor" in district -> "SGR07"
                "klang" in district -> "SGR08"
                "kuala langat" in district -> "SGR09"
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun currentLocation(manager: LocationManager): Location? {
        val providers = manager.getProviders(true)
        val recent = providers.mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            .filter { System.currentTimeMillis() - it.time in 0..600_000L }
            .minByOrNull { it.accuracy.takeIf { a -> a > 0f } ?: Float.MAX_VALUE }
        if (recent != null) return recent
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
                    providers.contains(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                    providers.contains(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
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

    private fun extractLegacyZone(root: JSONObject): String? {
        val valid = setOf("JHR01", "JHR02", "KDH01", "KDH02", "KTN01", "MLK01", "NGS01", "PHG01", "PNG01", "PRK01", "PRK02", "PLS01", "SGR01", "SGR02", "SGR03", "SGR04", "SGR05", "SGR06", "SGR07", "SGR08", "SGR09", "TRG01", "WLY01", "LBN01")
        fun find(value: Any?): String? = when (value) {
            is String -> value.takeIf { it in valid }
            is JSONObject -> value.keys().asSequence().mapNotNull { find(value.opt(it)) }.firstOrNull()
            is JSONArray -> (0 until value.length()).asSequence().mapNotNull { find(value.opt(it)) }.firstOrNull()
            else -> null
        }
        return find(root)
    }
}
