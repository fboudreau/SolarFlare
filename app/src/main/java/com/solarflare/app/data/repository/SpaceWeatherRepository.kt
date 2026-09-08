package com.solarflare.app.data.repository

import android.content.Context
import com.solarflare.app.data.model.KpReading
import com.solarflare.app.data.model.SpaceWeatherSnapshot
import com.solarflare.app.data.network.NoaaApiService
import com.solarflare.app.data.network.WeatherApiService
import com.solarflare.app.util.NetworkUtils.retryIO
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Fetches raw NOAA data and turns it into the aggregated, human-readable
 * SpaceWeatherSnapshot the UI displays. Also owns the Kp -> visibility-band
 * translation used both on the dashboard and by KpAlertWorker.
 */
class SpaceWeatherRepository(
    private val api: NoaaApiService,
    private val weatherApi: WeatherApiService? = null,
    private val context: Context? = null
) {

    private var cachedKp: KpReading? = null
    private var cachedSpeed: Double? = null
    private var cachedBz: Double? = null
    private var lastFetchTime = 0L
    private val cacheTimeout = 60_000L // 1 minute
    private val kpMutex = Mutex()
    private val speedMutex = Mutex()
    private val bzMutex = Mutex()
    
    private val json = Json { ignoreUnknownKeys = true }

    fun getPersistedSnapshot(): SpaceWeatherSnapshot? {
        val prefs = context?.getSharedPreferences("weather_cache", Context.MODE_PRIVATE) ?: return null
        val data = prefs.getString("last_snapshot", null) ?: return null
        return try {
            json.decodeFromString<SpaceWeatherSnapshot>(data)
        } catch (e: Exception) {
            null
        }
    }

    private fun persistSnapshot(snapshot: SpaceWeatherSnapshot) {
        val prefs = context?.getSharedPreferences("weather_cache", Context.MODE_PRIVATE) ?: return
        try {
            val data = json.encodeToString(snapshot)
            prefs.edit().putString("last_snapshot", data).apply()
        } catch (e: Exception) {
            // Ignore
        }
    }

    /** Kp -> lowest magnetic latitude the aurora is typically visible at. */
    private val kpVisibilityBands: List<Pair<Double, Pair<Double, String>>> = listOf(
        9.0 to (40.0 to "Extreme storm — aurora visible unusually far from the poles"),
        7.0 to (45.0 to "Severe storm — mid-latitudes should get a good show"),
        6.0 to (50.0 to "Strong storm — much of the northern US / Europe in range"),
        5.0 to (55.0 to "Moderate storm — UK, southern Canada, northern US states possible"),
        4.0 to (58.0 to "Minor storm — far-north regions (Scandinavia, Alaska, N. Canada)"),
        3.0 to (62.0 to "Quiet — only far-north skywatchers likely to see anything"),
        0.0 to (70.0 to "Calm — aurora activity confined near the poles"),
    )

    fun describeForKp(kp: Double): Pair<Double, String> {
        val match = kpVisibilityBands.firstOrNull { kp >= it.first } ?: kpVisibilityBands.last()
        return match.second
    }

    /** True if a user at [userMagneticLat] (absolute value, degrees) should see aurora at this [kp]. */
    fun isVisibleAtLatitude(kp: Double, userMagneticLat: Double): Boolean {
        val (minLat, _) = describeForKp(kp)
        return userMagneticLat >= minLat
    }

    suspend fun getLatestKp(): KpReading {
        return retryIO {
            val raw = api.getPlanetaryKIndex().jsonArray
            val lastEntry = raw.last().jsonObject
            val timeTag = lastEntry["time_tag"]?.jsonPrimitive?.content ?: ""
            val kp = lastEntry["kp"]?.jsonPrimitive?.content?.toDoubleOrNull() ?: 0.0
            KpReading(timeTag = timeTag, kpIndex = kp).also {
                cachedKp = it
                lastFetchTime = System.currentTimeMillis()
            }
        }
    }

    suspend fun getLatestSolarWindSpeed(): Double? {
        return runCatching {
            retryIO {
                val raw = api.getSolarWindPlasma().jsonArray
                val lastEntry = raw.last().jsonObject
                lastEntry["proton_speed"]?.jsonPrimitive?.content?.toDoubleOrNull()?.also {
                    cachedSpeed = it
                }
            }
        }.getOrNull()
    }

    suspend fun getLatestBz(): Double? {
        return runCatching {
            retryIO {
                val raw = api.getSolarWindMag().jsonArray
                val lastEntry = raw.last().jsonObject
                lastEntry["bz_gsm"]?.jsonPrimitive?.content?.toDoubleOrNull()?.also {
                    cachedBz = it
                }
            }
        }.getOrNull()
    }

    suspend fun getCloudCover(lat: Double, lon: Double, apiKey: String): Int? = runCatching {
        retryIO {
            android.util.Log.d("SpaceWeatherRepository", "Fetching weather for $lat, $lon")
            val response = weatherApi?.getCurrentWeather(lat, lon, apiKey)
            android.util.Log.d("SpaceWeatherRepository", "Weather response: $response")
            response?.clouds?.all
        }
    }.onFailure {
        android.util.Log.e("SpaceWeatherRepository", "Weather fetch failed after retries", it)
    }.getOrNull()

    suspend fun getSnapshot(
        locationDeferred: Deferred<android.location.Location?>? = null,
        weatherApiKey: String? = null
    ): SpaceWeatherSnapshot = coroutineScope {
        // Start NOAA calls immediately in parallel
        val kpJob = async { runCatching { getLatestKp() }.getOrNull() }
        val speedJob = async { getLatestSolarWindSpeed() }
        val bzJob = async { getLatestBz() }
        
        // Weather depends on location
        val cloudJob = async {
            try {
                val loc = locationDeferred?.await()
                if (loc != null && weatherApiKey != null) {
                    getCloudCover(loc.latitude, loc.longitude, weatherApiKey)
                } else null
            } catch (e: Exception) {
                null
            }
        }

        val kpReading = kpJob.await()
        val speed = speedJob.await()
        val bz = bzJob.await()
        val cloudCover = cloudJob.await()

        val kp = kpReading?.kpIndex ?: 0.0
        val (minLat, summary) = describeForKp(kp)

        val bzNote = when {
            bz == null -> ""
            bz < -5 -> " A southward-tilted magnetic field (Bz strongly negative) is boosting the odds further."
            else -> ""
        }

        SpaceWeatherSnapshot(
            kpIndex = kp,
            kpTimeTag = kpReading?.timeTag ?: "Unknown",
            solarWindSpeedKmS = speed,
            bzNanotesla = bz,
            plainLanguageSummary = if (kpReading == null) "Satellite connection unstable. Retrying..." else (summary + bzNote),
            auroraVisibilityBand = "Visible from ~${minLat.toInt()}° magnetic latitude and up",
            cloudCover = cloudCover
        ).also {
            if (kpReading != null) persistSnapshot(it)
        }
    }
}
