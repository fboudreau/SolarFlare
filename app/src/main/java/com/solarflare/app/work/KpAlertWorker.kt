package com.solarflare.app.work

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.solarflare.app.data.network.NetworkModule
import com.solarflare.app.data.repository.SpaceWeatherRepository
import com.solarflare.app.notification.NotificationHelper
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.abs

/**
 * Periodic worker (see WorkScheduler for the 15-30 min cadence). On each run:
 * 1. Fetch the current Kp index from NOAA.
 * 2. Get a coarse last-known location (no fresh GPS fix needed).
 * 3. If Kp >= the user's threshold AND their latitude band is in the
 *    auroral oval for that Kp, fire a local notification.
 *
 * This is the client-side implementation described in ARCHITECTURE.md §5.
 * It's simple and needs no backend, but every device polling NOAA
 * independently is less battery-friendly than the FCM-topic alternative
 * also described there — swap this out once you have a backend.
 */
class KpAlertWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    private val repository = NetworkModule.getSpaceWeatherRepository(context)

    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val kpThreshold = prefs.getFloat(KEY_KP_THRESHOLD, DEFAULT_KP_THRESHOLD).toDouble()

        return try {
            val kpReading = repository.getLatestKp()
            if (kpReading.kpIndex < kpThreshold) return Result.success()

            val lat = getLastKnownLatitude() ?: return Result.success()
            val magneticLatApprox = abs(lat) // MVP approximation, see ARCHITECTURE.md §4

            if (repository.isVisibleAtLatitude(kpReading.kpIndex, magneticLatApprox)) {
                // For the worker, we don't need the full snapshot with cloud cover, 
                // just the summary for the notification. But repository.getSnapshot 
                // signature changed. We can just use null for location.
                val snapshot = repository.getSnapshot(null, null)
                NotificationHelper.showKpAlert(
                    applicationContext,
                    kp = kpReading.kpIndex,
                    plainLanguage = snapshot.plainLanguageSummary,
                )
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun getLastKnownLatitude(): Double? {
        val hasFine = ContextCompat.checkSelfPermission(
            applicationContext, Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            applicationContext, Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return null

        val client = LocationServices.getFusedLocationProviderClient(applicationContext)
        val request = CurrentLocationRequest.Builder()
            .setPriority(Priority.PRIORITY_BALANCED_POWER_ACCURACY)
            .build()

        return suspendCancellableCoroutine { cont ->
            client.getCurrentLocation(request, null)
                .addOnSuccessListener { location -> cont.resume(location?.latitude) }
                .addOnFailureListener { cont.resume(null) }
        }
    }

    companion object {
        const val PREFS_NAME = "solarflare_prefs"
        const val KEY_KP_THRESHOLD = "kp_threshold"
        const val DEFAULT_KP_THRESHOLD = 5.0f
        const val WORK_NAME = "kp_alert_worker"
    }
}
