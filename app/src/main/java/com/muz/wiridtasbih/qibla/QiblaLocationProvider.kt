package com.muz.wiridtasbih.qibla

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import com.muz.wiridtasbih.data.preferences.AppPreferencesRepository
import com.muz.wiridtasbih.data.preferences.CachedLocation
import com.muz.wiridtasbih.ui.permissions.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Sumber lokasi semasa bagi kompas kiblat.
 * Tiada pilihan bandar lalai (default) secara senyap — jika GPS langsung tiada,
 * hanya lokasi simpanan terakhir (cache) dengan label masa jelas digunakan.
 */
enum class QiblaLocationSource {
    LIVE_GPS,
    CACHED_LAST,
    UNAVAILABLE
}

data class QiblaLocationState(
    val location: CachedLocation? = null,
    val source: QiblaLocationSource = QiblaLocationSource.UNAVAILABLE,
    val isSearchingLive: Boolean = false,
    val isLocationServiceEnabled: Boolean = true,
    val statusMessage: String = ""
)

/**
 * Pembekal lokasi GPS natif Android (tanpa Google Play Services) yang menyokong:
 * - Kemas kini GPS langsung (GPS / Network / Fused Android 12+)
 * - Simpanan cache lokasi terakhir yang sah ke AppPreferencesRepository
 * - Resolusi nama kawasan secara latar belakang (gagal dengan tenang jika offline)
 */
class QiblaLocationProvider(
    context: Context,
    private val prefsRepo: AppPreferencesRepository
) {
    private val appContext = context.applicationContext
    private val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(buildInitialState())
    val state: StateFlow<QiblaLocationState> = _state.asStateFlow()

    private var activeListener: LocationListener? = null
    private var timeoutJob: Job? = null
    private var geocodeJob: Job? = null

    private fun buildInitialState(): QiblaLocationState {
        val cached = prefsRepo.state.value.cachedLocation
        val enabled = isAnyProviderEnabled()
        return if (cached != null) {
            QiblaLocationState(
                location = cached,
                source = QiblaLocationSource.CACHED_LAST,
                isSearchingLive = false,
                isLocationServiceEnabled = enabled,
                statusMessage = "Menggunakan lokasi simpanan terakhir sementara menunggu GPS."
            )
        } else {
            QiblaLocationState(
                location = null,
                source = QiblaLocationSource.UNAVAILABLE,
                isSearchingLive = false,
                isLocationServiceEnabled = enabled,
                statusMessage = "Tiada lokasi GPS lagi."
            )
        }
    }

    fun isAnyProviderEnabled(): Boolean {
        return runCatching {
            val gps = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            val net = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            gps || net
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    fun requestLiveLocation() {
        stopUpdates()

        val cached = prefsRepo.state.value.cachedLocation
        if (!PermissionHelper.hasAnyLocation(appContext)) {
            _state.value = QiblaLocationState(
                location = cached,
                source = if (cached != null) QiblaLocationSource.CACHED_LAST else QiblaLocationSource.UNAVAILABLE,
                isSearchingLive = false,
                isLocationServiceEnabled = isAnyProviderEnabled(),
                statusMessage = "Kebenaran lokasi belum diberikan."
            )
            return
        }

        val enabledProviders = availableProviders()
        if (enabledProviders.isEmpty()) {
            _state.value = QiblaLocationState(
                location = cached,
                source = if (cached != null) QiblaLocationSource.CACHED_LAST else QiblaLocationSource.UNAVAILABLE,
                isSearchingLive = false,
                isLocationServiceEnabled = false,
                statusMessage = "Perkhidmatan Lokasi (GPS) peranti dimatikan."
            )
            return
        }

        // Semak lokasi terakhir sistem jika masih segar (< 10 minit) sebagai pemula pantas
        val recentSystemLoc = getFreshestLastKnown(enabledProviders)
        if (recentSystemLoc != null) {
            val ageMs = System.currentTimeMillis() - recentSystemLoc.time
            val isVeryFresh = ageMs in 0L..FRESH_LOCATION_MS && recentSystemLoc.accuracy in 1f..120f
            val mapped = toCachedLocation(recentSystemLoc, cached?.label.orEmpty())
            prefsRepo.saveCachedLocation(mapped)
            _state.value = QiblaLocationState(
                location = mapped,
                source = if (isVeryFresh) QiblaLocationSource.LIVE_GPS else QiblaLocationSource.CACHED_LAST,
                isSearchingLive = true,
                isLocationServiceEnabled = true,
                statusMessage = "Memperhalusi isyarat GPS semasa..."
            )
            resolvePlaceLabelAsync(mapped)
        } else {
            _state.value = QiblaLocationState(
                location = cached,
                source = if (cached != null) QiblaLocationSource.CACHED_LAST else QiblaLocationSource.UNAVAILABLE,
                isSearchingLive = true,
                isLocationServiceEnabled = true,
                statusMessage = "Mencari isyarat GPS semasa..."
            )
        }

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                if (!isValidCoordinate(location.latitude, location.longitude)) return
                val existingLabel = _state.value.location?.label.orEmpty()
                val fresh = toCachedLocation(location, existingLabel)
                prefsRepo.saveCachedLocation(fresh)
                _state.value = QiblaLocationState(
                    location = fresh,
                    source = QiblaLocationSource.LIVE_GPS,
                    isSearchingLive = false,
                    isLocationServiceEnabled = true,
                    statusMessage = "Lokasi GPS langsung dikemas kini."
                )
                resolvePlaceLabelAsync(fresh)
                // Hentikan listener setelah mendapat bacaan tepat (< 60m) bagi menjimatkan bateri
                if (location.accuracy in 1f..60f) {
                    stopUpdates()
                }
            }

            @Deprecated("Deprecated in API 29")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }

        activeListener = listener
        for (provider in enabledProviders) {
            runCatching {
                locationManager.requestLocationUpdates(
                    provider,
                    1500L,
                    5f,
                    listener,
                    Looper.getMainLooper()
                )
            }
        }

        timeoutJob = scope.launch {
            delay(SEARCH_TIMEOUT_MS)
            stopUpdates()
            val cur = _state.value
            if (cur.isSearchingLive) {
                val fallback = cur.location ?: prefsRepo.state.value.cachedLocation
                _state.value = cur.copy(
                    location = fallback,
                    source = if (fallback != null && cur.source != QiblaLocationSource.LIVE_GPS) {
                        QiblaLocationSource.CACHED_LAST
                    } else {
                        cur.source
                    },
                    isSearchingLive = false,
                    statusMessage = if (fallback != null) {
                        "Isyarat GPS lemah di dalam bangunan. Menggunakan lokasi simpanan terakhir."
                    } else {
                        "Gagal mengesan isyarat GPS. Cuba bergerak ke kawasan terbuka dan tekan muat semula."
                    }
                )
            }
        }
    }

    fun clearCachedLocation() {
        prefsRepo.clearCachedLocation()
        _state.value = QiblaLocationState(
            location = null,
            source = QiblaLocationSource.UNAVAILABLE,
            isSearchingLive = false,
            isLocationServiceEnabled = isAnyProviderEnabled(),
            statusMessage = "Lokasi simpanan dipadam. Sila kemas kini GPS."
        )
    }

    fun stopUpdates() {
        timeoutJob?.cancel()
        timeoutJob = null
        activeListener?.let { listener ->
            runCatching { locationManager.removeUpdates(listener) }
        }
        activeListener = null
    }

    fun release() {
        stopUpdates()
        geocodeJob?.cancel()
        scope.cancel()
    }

    private fun availableProviders(): List<String> {
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
        }
        return candidates.filter { provider ->
            runCatching { locationManager.isProviderEnabled(provider) }.getOrDefault(false)
        }
    }

    @SuppressLint("MissingPermission")
    private fun getFreshestLastKnown(providers: List<String>): Location? {
        var best: Location? = null
        for (provider in providers) {
            val loc = runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (!isValidCoordinate(loc.latitude, loc.longitude)) continue
            if (best == null || loc.time > best.time) {
                best = loc
            }
        }
        return best
    }

    private fun toCachedLocation(location: Location, fallbackLabel: String): CachedLocation {
        return CachedLocation(
            latitude = location.latitude,
            longitude = location.longitude,
            altitude = if (location.hasAltitude()) location.altitude else 0.0,
            accuracyMeters = if (location.hasAccuracy()) location.accuracy else 0f,
            updatedAtMillis = if (location.time > 0L) location.time else System.currentTimeMillis(),
            label = fallbackLabel
        )
    }

    private fun resolvePlaceLabelAsync(target: CachedLocation) {
        if (!Geocoder.isPresent()) return
        geocodeJob?.cancel()
        geocodeJob = scope.launch {
            val resolved = withContext(Dispatchers.IO) {
                runCatching {
                    val geocoder = Geocoder(appContext, Locale("ms", "MY"))
                    @Suppress("DEPRECATION")
                    val list = geocoder.getFromLocation(target.latitude, target.longitude, 1)
                    val addr = list?.firstOrNull()
                    val parts = listOfNotNull(
                        addr?.locality?.takeIf { it.isNotBlank() }
                            ?: addr?.subAdminArea?.takeIf { it.isNotBlank() },
                        addr?.adminArea?.takeIf { it.isNotBlank() }
                    ).distinct()
                    parts.joinToString(", ")
                }.getOrDefault("")
            }
            if (resolved.isNotBlank()) {
                val updated = target.copy(label = resolved)
                prefsRepo.saveCachedLocation(updated)
                val cur = _state.value
                if (cur.location != null &&
                    cur.location.latitude == target.latitude &&
                    cur.location.longitude == target.longitude
                ) {
                    _state.value = cur.copy(location = updated)
                }
            }
        }
    }

    private fun isValidCoordinate(lat: Double, lon: Double): Boolean {
        if (lat.isNaN() || lon.isNaN() || lat.isInfinite() || lon.isInfinite()) return false
        if (lat == 0.0 && lon == 0.0) return false
        return lat in -90.0..90.0 && lon in -180.0..180.0
    }

    companion object {
        private const val FRESH_LOCATION_MS = 10 * 60 * 1000L
        private const val SEARCH_TIMEOUT_MS = 20_000L
    }
}
