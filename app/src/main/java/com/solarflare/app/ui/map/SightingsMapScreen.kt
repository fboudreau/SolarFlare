package com.solarflare.app.ui.map

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.solarflare.app.data.model.Sighting

/**
 * Renders sightings as markers. This is intentionally the simplest possible
 * version — swap the Marker loop for HeatmapTileProvider (maps-utils) once
 * you have real sighting volume; a handful of markers doesn't need a heat
 * map yet, and Marker gives you tap-to-view-photo for free.
 *
 * Requires MAPS_API_KEY in local.properties (see ARCHITECTURE.md §10) or
 * this screen will render a blank/grey map.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SightingsMapScreen(
    sightings: List<Sighting>,
    onAddSighting: () -> Unit,
    onMarkerClick: (Sighting) -> Unit,
) {
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(60.0, 0.0), 2.5f) // world view, aurora-belt biased
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Sightings") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddSighting) {
                Icon(Icons.Filled.Add, contentDescription = "Add sighting")
            }
        },
    ) { padding ->
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
        ) {
            sightings.forEach { sighting ->
                Marker(
                    state = MarkerState(position = LatLng(sighting.lat, sighting.lng)),
                    title = "Kp ${sighting.kpAtCapture} sighting",
                    onClick = {
                        onMarkerClick(sighting)
                        true
                    },
                )
            }
        }
    }
}
