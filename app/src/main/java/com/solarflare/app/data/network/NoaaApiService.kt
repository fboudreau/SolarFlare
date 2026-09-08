package com.solarflare.app.data.network

import com.solarflare.app.data.model.SolarWindMagRow
import com.solarflare.app.data.model.SolarWindPlasmaRow
import com.solarflare.app.data.model.SpaceWeatherAlert
import kotlinx.serialization.json.JsonElement
import retrofit2.http.GET

/**
 * All endpoints are free, public, and require no API key.
 * Base URL: https://services.swpc.noaa.gov/
 */
interface NoaaApiService {

    // Returns a raw JSON array-of-arrays: [["time_tag","Kp",...], ["2024-...","5.33",...], ...]
    // Parsed manually in SpaceWeatherRepository since it isn't a fixed-shape object.
    @GET("products/noaa-planetary-k-index.json")
    suspend fun getPlanetaryKIndex(): JsonElement

    @GET("products/summary/solar-wind-speed.json")
    suspend fun getSolarWindPlasma(): JsonElement

    @GET("products/summary/solar-wind-mag-field.json")
    suspend fun getSolarWindMag(): JsonElement

    @GET("products/alerts.json")
    suspend fun getAlerts(): List<SpaceWeatherAlert>
}
