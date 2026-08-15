package com.solarflare.app.data.repository

import com.solarflare.app.data.model.KpReading
import com.solarflare.app.data.model.SpaceWeatherSnapshot
import com.solarflare.app.data.network.NoaaApiService
import com.solarflare.app.data.network.WeatherApiService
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
    private val weatherApi: WeatherApiService? = null
) {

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

    private fun describeForKp(kp: Double): Pair<Double, String> {
        val match = kpVisibilityBands.firstOrNull { kp >= it.first } ?: kpVisibilityBands.last()
        return match.second
    }

    /** True if a user at [userMagneticLat] (absolute value, degrees) should see aurora at this [kp]. */
    fun isVisibleAtLatitude(kp: Double, userMagneticLat: Double): Boolean {
        val (minLat, _) = describeForKp(kp)
        return userMagneticLat >= minLat
    }

    suspend fun getLatestKp(): KpReading {
        val raw = api.getPlanetaryKIndex().jsonArray
        // NOAA switched from tabular array-of-arrays to an array of objects.
        val lastEntry = raw.last().jsonObject
        val timeTag = lastEntry["time_tag"]?.jsonPrimitive?.content ?: ""
        val kp = lastEntry["kp"]?.jsonPrimitive?.content?.toDoubleOrNull() ?: 0.0
        return KpReading(timeTag = timeTag, kpIndex = kp)
    }

    suspend fun getLatestSolarWindSpeed(): Double? = runCatching {
        val raw = api.getSolarWindPlasma().jsonArray
        // NOAA RTSW JSON is an array of objects.
        val lastEntry = raw.last().jsonObject
        lastEntry["proton_speed"]?.jsonPrimitive?.content?.toDoubleOrNull()
    }.getOrNull()

    suspend fun getLatestBz(): Double? = runCatching {
        val raw = api.getSolarWindMag().jsonArray
        // NOAA RTSW JSON is an array of objects.
        val lastEntry = raw.last().jsonObject
        lastEntry["bz_gsm"]?.jsonPrimitive?.content?.toDoubleOrNull()
    }.getOrNull()

    suspend fun getCloudCover(lat: Double, lon: Double, apiKey: String): Int? = runCatching {
        android.util.Log.d("SpaceWeatherRepository", "Fetching weather for $lat, $lon")
        val response = weatherApi?.getCurrentWeather(lat, lon, apiKey)
        android.util.Log.d("SpaceWeatherRepository", "Weather response: $response")
        response?.clouds?.all
    }.onFailure {
        android.util.Log.e("SpaceWeatherRepository", "Weather fetch failed", it)
    }.getOrNull()

    suspend fun getSnapshot(lat: Double? = null, lon: Double? = null, weatherApiKey: String? = null): SpaceWeatherSnapshot {
        val kpReading = getLatestKp()
        val speed = getLatestSolarWindSpeed()
        val bz = getLatestBz()
        val cloudCover = if (lat != null && lon != null && weatherApiKey != null) {
            getCloudCover(lat, lon, weatherApiKey)
        } else null

        val (minLat, summary) = describeForKp(kpReading.kpIndex)

        val bzNote = when {
            bz == null -> ""
            bz < -5 -> " A southward-tilted magnetic field (Bz strongly negative) is boosting the odds further."
            else -> ""
        }

        return SpaceWeatherSnapshot(
            kpIndex = kpReading.kpIndex,
            kpTimeTag = kpReading.timeTag,
            solarWindSpeedKmS = speed,
            bzNanotesla = bz,
            plainLanguageSummary = summary + bzNote,
            auroraVisibilityBand = "Visible from ~${minLat.toInt()}° magnetic latitude and up",
            cloudCover = cloudCover
        )
    }
}
