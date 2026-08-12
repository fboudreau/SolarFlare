package com.solarflare.app.data.model

import kotlinx.serialization.Serializable

/**
 * NOAA's planetary-k-index.json returns an array of arrays (first row = header),
 * e.g. ["time_tag","Kp","a_running","station_count"].
 * We parse it into this typed model in the repository layer rather than
 * relying on annotated field names, since the raw payload is header + rows.
 */
data class KpReading(
    val timeTag: String,
    val kpIndex: Double,
)

@Serializable
data class SolarWindPlasmaRow(
    val timeTag: String? = null,
    val density: String? = null,
    val speed: String? = null,
    val temperature: String? = null,
)

@Serializable
data class SolarWindMagRow(
    val timeTag: String? = null,
    val bx: String? = null,
    val by: String? = null,
    val bz: String? = null,
    val lonGsm: String? = null,
    val latGsm: String? = null,
    val bt: String? = null,
)

@Serializable
data class SpaceWeatherAlert(
    val productId: String? = null,
    val issueDatetime: String? = null,
    val message: String? = null,
)

/** Aggregated snapshot the UI actually consumes. */
data class SpaceWeatherSnapshot(
    val kpIndex: Double,
    val kpTimeTag: String,
    val solarWindSpeedKmS: Double?,
    val bzNanotesla: Double?,
    val plainLanguageSummary: String,
    val auroraVisibilityBand: String,
)

/** A single crowdsourced aurora sighting. */
data class Sighting(
    val id: String,
    val lat: Double,
    val lng: Double,
    val timestampMillis: Long,
    val imageUrl: String,
    val kpAtCapture: Double,
)
