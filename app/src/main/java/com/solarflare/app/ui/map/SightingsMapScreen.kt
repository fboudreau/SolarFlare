package com.solarflare.app.ui.map

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.UrlTileProvider
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.TileOverlay
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.heatmaps.HeatmapTileProvider
import com.solarflare.app.BuildConfig
import com.solarflare.app.data.model.Sighting
import kotlinx.coroutines.launch
import java.net.URL

/**
 * Renders sightings as markers. Includes an address search bar and my-location support.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SightingsMapScreen(
    viewModel: MapViewModel,
    onAddSighting: () -> Unit,
) {
    val sightings by viewModel.sightings.collectAsState()
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(60.0, 0.0), 2.5f)
    }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    
    val sheetState = rememberModalBottomSheetState()
    var selectedSighting by remember { mutableStateOf<Sighting?>(null) }
    val ownerName by viewModel.selectedSightingOwnerName.collectAsState()

    val hasLocationPermission = remember {
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    val cloudTileProvider = remember {
        object : UrlTileProvider(256, 256) {
            override fun getTileUrl(x: Int, y: Int, zoom: Int): URL? {
                val apiKey = BuildConfig.WEATHER_API_KEY
                if (apiKey.isBlank()) return null
                return URL("https://tile.openweathermap.org/map/clouds_new/$zoom/$x/$y.png?appid=$apiKey")
            }
        }
    }

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            viewModel.getCurrentLocation(context)?.let { location ->
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(location, 10f)
                )
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Sightings") })
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddSighting,
                modifier = Modifier.padding(bottom = 120.dp) // Move up for carousel
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add sighting")
            }
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            val heatmapProvider = remember(sightings) {
                if (sightings.isEmpty()) null
                else HeatmapTileProvider.Builder()
                    .data(sightings.map { LatLng(it.lat, it.lng) })
                    .radius(40)
                    .build()
            }

            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(isMyLocationEnabled = hasLocationPermission),
                uiSettings = MapUiSettings(myLocationButtonEnabled = hasLocationPermission),
            ) {
                TileOverlay(tileProvider = cloudTileProvider, transparency = 0.3f)

                if (heatmapProvider != null) {
                    TileOverlay(tileProvider = heatmapProvider)
                }

                sightings.forEach { sighting ->
                    Marker(
                        state = MarkerState(position = LatLng(sighting.lat, sighting.lng)),
                        title = "Kp ${sighting.kpAtCapture} sighting",
                        onClick = {
                            viewModel.selectSighting(sighting)
                            selectedSighting = sighting
                            true
                        },
                    )
                }
            }

            if (selectedSighting != null) {
                ModalBottomSheet(
                    onDismissRequest = {
                        selectedSighting = null
                        viewModel.selectSighting(null)
                    },
                    sheetState = sheetState
                ) {
                    SightingDetailSheet(
                        sighting = selectedSighting!!,
                        ownerName = ownerName,
                        commentsFlow = viewModel.comments,
                        onPostComment = { text -> viewModel.postComment(selectedSighting!!.id, text) },
                        onReport = { sighting ->
                            viewModel.reportSighting(sighting.id)
                        },
                        onDelete = { sighting ->
                            viewModel.deleteSighting(sighting)
                            selectedSighting = null
                            viewModel.selectSighting(null)
                        }
                    )
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                TextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    placeholder = { Text("Search address, city...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            viewModel.searchAddress(context, searchQuery) { result ->
                                if (result != null) {
                                    scope.launch {
                                        cameraPositionState.animate(
                                            CameraUpdateFactory.newLatLngZoom(result, 10f)
                                        )
                                    }
                                }
                            }
                        }
                    )
                )
                
                Box(modifier = Modifier.weight(1f))

                // Recent Sightings Carousel
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.4f))
                        .padding(vertical = 12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(sightings.take(10)) { sighting ->
                        RecentSightingCard(
                            sighting = sighting,
                            onClick = {
                                scope.launch {
                                    cameraPositionState.animate(
                                        CameraUpdateFactory.newLatLngZoom(
                                            LatLng(sighting.lat, sighting.lng), 10f
                                        )
                                    )
                                    viewModel.selectSighting(sighting)
                                    selectedSighting = sighting
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecentSightingCard(
    sighting: Sighting,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.width(110.dp),
        color = Color.Black.copy(alpha = 0.6f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.2f))
    ) {
        Column {
            AsyncImage(
                model = sighting.imageUrl,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = "KP ${sighting.kpAtCapture}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}
