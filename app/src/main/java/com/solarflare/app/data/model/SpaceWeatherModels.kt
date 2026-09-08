package com.solarflare.app.data.model

import androidx.compose.ui.graphics.Color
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
@Serializable
data class SpaceWeatherSnapshot(
    val kpIndex: Double,
    val kpTimeTag: String,
    val solarWindSpeedKmS: Double?,
    val bzNanotesla: Double?,
    val plainLanguageSummary: String,
    val auroraVisibilityBand: String,
    val cloudCover: Int? = null // Percentage
) {
    val kpColor: Color
        get() = when {
            kpIndex >= 7.0 -> Color(0xFFFF1744) // Intense Red/Magenta
            kpIndex >= 5.0 -> Color(0xFFFFD600) // Amber/Yellow
            kpIndex >= 3.0 -> Color(0xFF00E676) // Bright Green
            else -> Color(0xFF00B8D4) // Calm Teal/Blue
        }

    fun updatedSummary(summary: String): SpaceWeatherSnapshot {
        val bzNote = when {
            bzNanotesla == null -> ""
            bzNanotesla < -5 -> " A southward-tilted magnetic field (Bz strongly negative) is boosting the odds further."
            else -> ""
        }
        return this.copy(plainLanguageSummary = summary + bzNote)
    }
}

/** A single crowdsourced aurora sighting. */
data class Sighting(
    val id: String,
    val userId: String, // UID of the owner
    val lat: Double,
    val lng: Double,
    val timestampMillis: Long,
    val imageUrl: String,
    val kpAtCapture: Double,
    val reportCount: Int = 0,
)

/** A comment on a sighting. */
data class Comment(
    val id: String,
    val sightingId: String,
    val userId: String,
    val text: String,
    val timestampMillis: Long,
)
