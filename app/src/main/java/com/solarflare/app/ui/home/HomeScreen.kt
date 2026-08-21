package com.solarflare.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.solarflare.app.R
import com.solarflare.app.data.model.SpaceWeatherSnapshot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    var detailTitle by remember { mutableStateOf<String?>(null) }
    var detailContent by remember { mutableStateOf<String?>(null) }

    // Initial load with location
    LaunchedEffect(Unit) {
        viewModel.refresh(context)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Fixed Aurora Background
        Image(
            painter = painterResource(id = R.drawable.splash_image),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        // Darken the background for readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
        )

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            "SOLAR FLARE",
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 4.sp,
                            color = Color.White
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = Color.White
                    )
                )
            },
            bottomBar = {
                BannerAd(modifier = Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.4f)))
            }
        ) { padding ->
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { viewModel.refresh(context) },
                modifier = Modifier.padding(padding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    when (val s = state) {
                        is HomeUiState.Loading -> Box(
                            modifier = Modifier.fillMaxSize().weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Color(0xFF00E676))
                        }

                        is HomeUiState.Error -> Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("COMMUNICATIONS LOST", color = Color.Red, fontWeight = FontWeight.Bold)
                            Text(s.message, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            Spacer(Modifier.height(16.dp))
                            Button(onClick = { viewModel.refresh() }) { Text("RETRY SYNC") }
                        }

                        is HomeUiState.Loaded -> {
                            val accentColor = s.snapshot.kpColor

                            KpCard(
                                kp = s.snapshot.kpIndex,
                                summary = s.snapshot.plainLanguageSummary,
                                accentColor = accentColor,
                                onClick = {
                                    detailTitle = "Planetary K-index"
                                    detailContent = "The Kp-index describes the disturbance of the Earth's magnetic field. Values range from 0 to 9. A value of 5 or more indicates a geomagnetic storm.\n\nLast updated: ${s.snapshot.kpTimeTag}"
                                }
                            )

                            Text(
                                "REAL-TIME TELEMETRY",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.6f),
                                letterSpacing = 2.sp
                            )

                            // 2x2 Grid for metrics
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                DetailCard(
                                    title = "Solar Wind",
                                    value = s.snapshot.solarWindSpeedKmS?.let { "${it.toInt()} km/s" } ?: "---",
                                    unit = "Speed",
                                    accentColor = accentColor,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        detailTitle = "Solar Wind Speed"
                                        detailContent = "This is the speed of the plasma stream from the Sun. Normal speeds are 300-500 km/s. Fast streams (> 500 km/s) often lead to brighter auroras."
                                    }
                                )
                                DetailCard(
                                    title = "IMF Bz",
                                    value = s.snapshot.bzNanotesla?.let { "%.1f nT".format(it) } ?: "---",
                                    unit = "Z-Component",
                                    accentColor = accentColor,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        detailTitle = "IMF Bz (Z-component)"
                                        detailContent = "Bz is the north-south direction of the interplanetary magnetic field. When Bz is negative (southward), it more easily connects with Earth's magnetic field, triggering aurora activity."
                                    }
                                )
                            }

                            DetailCard(
                                title = "Aurora Visibility Band",
                                value = s.snapshot.auroraVisibilityBand,
                                unit = "Prediction",
                                accentColor = accentColor,
                                onClick = {
                                    detailTitle = "Visibility Estimate"
                                    detailContent = "This is a rough estimate of how far south the aurora might be visible based on the current Kp index. Actual visibility depends on local weather and light pollution."
                                }
                            )

                            DetailCard(
                                title = "Cloud Cover",
                                value = s.snapshot.cloudCover?.let { "$it%" } ?: "Unknown",
                                unit = "Atmospheric",
                                accentColor = accentColor,
                                onClick = {
                                    detailTitle = "Cloud Cover"
                                    detailContent = "Even with a high Kp index, clouds can block your view. Aim for less than 30% cloud cover for the best experience."
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (detailTitle != null) {
        AlertDialog(
            onDismissRequest = { detailTitle = null },
            title = { Text(detailTitle!!, color = Color.White) },
            text = { Text(detailContent ?: "", color = Color.White.copy(alpha = 0.8f)) },
            containerColor = Color(0xFF1A1A1A),
            confirmButton = {
                TextButton(onClick = { detailTitle = null }) {
                    Text("CLOSE", color = Color(0xFF00E676))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KpCard(kp: Double, summary: String, accentColor: Color, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = Color.Black.copy(alpha = 0.4f),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Brush.linearGradient(listOf(accentColor.copy(alpha = 0.8f), Color.Transparent))),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "CURRENT KP",
                style = MaterialTheme.typography.labelMedium,
                color = accentColor,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = kp.toString(),
                fontSize = 80.sp,
                fontWeight = FontWeight.Black,
                color = Color.White
            )
            Box(
                modifier = Modifier
                    .background(accentColor.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    summary.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailCard(
    title: String,
    value: String,
    unit: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        color = Color.Black.copy(alpha = 0.4f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.2f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title.uppercase(), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f), letterSpacing = 1.sp)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
            Text(unit, style = MaterialTheme.typography.labelSmall, color = accentColor.copy(alpha = 0.7f))
        }
    }
}

@Composable
fun BannerAd(modifier: Modifier = Modifier) {
    AndroidView<AdView>(
        modifier = modifier,
        factory = { context ->
            AdView(context).apply {
                setAdSize(AdSize.BANNER)
                // Production Ad Unit ID
                adUnitId = "ca-app-pub-5581632627565402/9067974211"
                loadAd(AdRequest.Builder().build())
            }
        }
    )
}
