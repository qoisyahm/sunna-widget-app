package id.sunna.app.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class SavedLocation(val lat: Double, val lon: Double, val name: String)


class LocationRepository(private val context: Context) {
    private val latKey = doublePreferencesKey("lat")
    private val lonKey = doublePreferencesKey("lon")
    private val nameKey = stringPreferencesKey("city")

    val location: Flow<SavedLocation?> = context.store.data.map { it.savedLocation() }

    suspend fun save(location: SavedLocation) {
        context.store.edit {
            it[latKey] = location.lat
            it[lonKey] = location.lon
            it[nameKey] = location.name
        }
    }

    /** Reads the device location once. Caller must hold ACCESS_COARSE_LOCATION. Returns null if unavailable. */
    @SuppressLint("MissingPermission")
    suspend fun detect(): SavedLocation? {
        val client = LocationServices.getFusedLocationProviderClient(context)
        val loc = suspendCancellableCoroutine<android.location.Location?> { cont ->
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                .addOnSuccessListener { cont.resume(it) }
                .addOnFailureListener { cont.resume(null) }
        } ?: return null
        return SavedLocation(loc.latitude, loc.longitude, cityName(loc.latitude, loc.longitude))
    }

    @Suppress("DEPRECATION") // the sync call is fine on a background thread
    private suspend fun cityName(lat: Double, lon: Double): String = withContext(Dispatchers.IO) {
        runCatching {
            val a = Geocoder(context, Locale.forLanguageTag("id-ID")).getFromLocation(lat, lon, 1)?.firstOrNull()
            a?.subLocality ?: a?.locality ?: a?.subAdminArea
        }.getOrNull() ?: "%.2f, %.2f".format(Locale.US, lat, lon)
    }
}
