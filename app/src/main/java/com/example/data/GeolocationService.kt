package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import androidx.activity.result.IntentSenderRequest
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.Granularity
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

data class HighAccuracyLocationFix(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float?,
    val isHighAccuracy: Boolean,
    val provider: String
)

sealed interface LocationSettingsCheckResult {
    data object Satisfied : LocationSettingsCheckResult
    data class ResolutionRequired(val intentSenderRequest: IntentSenderRequest) : LocationSettingsCheckResult
    data class Unavailable(val reason: String) : LocationSettingsCheckResult
}

/**
 * High-Accuracy Android Geolocation Service.
 * - Verifies GPS / High-Accuracy device settings via LocationServices.getSettingsClient
 *   (returning an IntentSenderRequest so UI can launch Android's native "Turn on High-Accuracy GPS" dialog).
 * - Requests PRIORITY_HIGH_ACCURACY fresh fixes when ACCESS_FINE_LOCATION is granted,
 *   with active single-update fallback for cold GPS receivers and LocationManager fallback.
 */
object GeolocationService {

    /**
     * Checks whether device location settings satisfy high-accuracy GPS requirements.
     * If GPS/High-Accuracy is disabled, returns [LocationSettingsCheckResult.ResolutionRequired]
     * containing an [IntentSenderRequest] for one-tap system resolution.
     */
    suspend fun checkHighAccuracySettings(context: Context): LocationSettingsCheckResult {
        return withTimeoutOrNull(4000L) {
            suspendCancellableCoroutine { cont ->
                try {
                    val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000L)
                        .setMinUpdateIntervalMillis(1500L)
                        .build()
                    val settingsRequest = LocationSettingsRequest.Builder()
                        .addLocationRequest(request)
                        .setAlwaysShow(true)
                        .build()
                    LocationServices.getSettingsClient(context)
                        .checkLocationSettings(settingsRequest)
                        .addOnSuccessListener {
                            if (cont.isActive) cont.resume(LocationSettingsCheckResult.Satisfied)
                        }
                        .addOnFailureListener { ex ->
                            if (!cont.isActive) return@addOnFailureListener
                            if (ex is ResolvableApiException) {
                                val intentSender = IntentSenderRequest.Builder(ex.resolution).build()
                                cont.resume(LocationSettingsCheckResult.ResolutionRequired(intentSender))
                            } else {
                                cont.resume(
                                    LocationSettingsCheckResult.Unavailable(
                                        ex.localizedMessage ?: "Location settings unavailable"
                                    )
                                )
                            }
                        }
                } catch (e: Exception) {
                    if (cont.isActive) {
                        cont.resume(
                            LocationSettingsCheckResult.Unavailable(
                                e.localizedMessage ?: "Location settings check failed"
                            )
                        )
                    }
                }
            }
        } ?: LocationSettingsCheckResult.Satisfied
    }

    fun isAnyDeviceLocationProviderEnabled(context: Context): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        val gps = runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
        val net = runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)
        return gps || net
    }

    /**
     * Multi-tier high-accuracy coordinate acquisition:
     * 1. FusedLocationProvider getCurrentLocation (PRIORITY_HIGH_ACCURACY when FINE granted, BALANCED when COARSE)
     * 2. Active single-shot requestLocationUpdates (handles cold GPS start cleanly)
     * 3. Fused lastLocation
     * 4. Native Android LocationManager lastKnown + active single update fallback
     */
    @SuppressLint("MissingPermission")
    suspend fun acquireLocation(
        context: Context,
        hasFinePermission: Boolean,
        hasCoarsePermission: Boolean
    ): HighAccuracyLocationFix? {
        if (!hasFinePermission && !hasCoarsePermission) return null

        val targetPriority = if (hasFinePermission) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }
        val targetGranularity = if (hasFinePermission) {
            Granularity.GRANULARITY_FINE
        } else {
            Granularity.GRANULARITY_COARSE
        }

        val fusedClient = runCatching {
            LocationServices.getFusedLocationProviderClient(context)
        }.getOrNull()

        if (fusedClient != null) {
            // Tier 1: Fresh CurrentLocationRequest with high accuracy
            val currentFix = withTimeoutOrNull(7000L) {
                suspendCancellableCoroutine<Location?> { cont ->
                    val cts = CancellationTokenSource()
                    cont.invokeOnCancellation { cts.cancel() }
                    val req = CurrentLocationRequest.Builder()
                        .setPriority(targetPriority)
                        .setGranularity(targetGranularity)
                        .setMaxUpdateAgeMillis(15_000L)
                        .setDurationMillis(6_500L)
                        .build()
                    fusedClient.getCurrentLocation(req, cts.token)
                        .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                        .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                }
            }
            if (currentFix != null) return currentFix.toFix(hasFinePermission)

            // Tier 2: Active single-shot LocationCallback (handles cold GPS receivers reliably)
            val activeFix = withTimeoutOrNull(7000L) {
                suspendCancellableCoroutine<Location?> { cont ->
                    val req = LocationRequest.Builder(targetPriority, 1000L)
                        .setGranularity(targetGranularity)
                        .setMinUpdateIntervalMillis(500L)
                        .setMaxUpdates(1)
                        .build()
                    val callback = object : LocationCallback() {
                        override fun onLocationResult(result: LocationResult) {
                            runCatching { fusedClient.removeLocationUpdates(this) }
                            if (cont.isActive) cont.resume(result.lastLocation)
                        }
                    }
                    cont.invokeOnCancellation { runCatching { fusedClient.removeLocationUpdates(callback) } }
                    runCatching {
                        fusedClient.requestLocationUpdates(req, callback, Looper.getMainLooper())
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
            if (activeFix != null) return activeFix.toFix(hasFinePermission)

            // Tier 3: Fused lastLocation
            val lastFused = withTimeoutOrNull(2500L) {
                suspendCancellableCoroutine<Location?> { cont ->
                    fusedClient.lastLocation
                        .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                        .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                }
            }
            if (lastFused != null) return lastFused.toFix(hasFinePermission)
        }

        // Tier 4: Native LocationManager fallback
        val locManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (locManager != null) {
            val providers = if (hasFinePermission) {
                listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            } else {
                listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            }
            val bestLast = providers.mapNotNull { p ->
                runCatching { locManager.getLastKnownLocation(p) }.getOrNull()
            }.maxByOrNull { it.time }
            if (bestLast != null) return bestLast.toFix(hasFinePermission)

            val activeProvider = when {
                hasFinePermission && runCatching { locManager.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false) ->
                    LocationManager.GPS_PROVIDER
                runCatching { locManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false) ->
                    LocationManager.NETWORK_PROVIDER
                else -> null
            }

            if (activeProvider != null) {
                val nativeFresh = withTimeoutOrNull(6000L) {
                    suspendCancellableCoroutine<Location?> { cont ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            val cancelSignal = CancellationSignal()
                            cont.invokeOnCancellation { cancelSignal.cancel() }
                            runCatching {
                                locManager.getCurrentLocation(activeProvider, cancelSignal, context.mainExecutor) { loc ->
                                    if (cont.isActive) cont.resume(loc)
                                }
                            }.onFailure {
                                if (cont.isActive) cont.resume(null)
                            }
                        } else {
                            val listener = object : LocationListener {
                                override fun onLocationChanged(location: Location) {
                                    runCatching { locManager.removeUpdates(this) }
                                    if (cont.isActive) cont.resume(location)
                                }
                            }
                            cont.invokeOnCancellation { runCatching { locManager.removeUpdates(listener) } }
                            @Suppress("DEPRECATION")
                            runCatching {
                                locManager.requestSingleUpdate(activeProvider, listener, Looper.getMainLooper())
                            }.onFailure {
                                if (cont.isActive) cont.resume(null)
                            }
                        }
                    }
                }
                if (nativeFresh != null) return nativeFresh.toFix(hasFinePermission)
            }
        }

        return null
    }

    private fun Location.toFix(hasFinePermission: Boolean): HighAccuracyLocationFix {
        val acc = if (hasAccuracy()) accuracy else null
        val highAcc = hasFinePermission && (acc == null || acc <= 100f)
        return HighAccuracyLocationFix(
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = acc,
            isHighAccuracy = highAcc,
            provider = provider ?: if (hasFinePermission) "fused_high_accuracy" else "fused_coarse"
        )
    }
}
