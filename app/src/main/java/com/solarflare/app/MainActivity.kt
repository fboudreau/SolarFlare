package com.solarflare.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.solarflare.app.ui.home.HomeScreen
import com.solarflare.app.ui.map.SightingsMapScreen
import com.solarflare.app.ui.theme.SolarFlareTheme
import com.solarflare.app.ui.upload.UploadSightingScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SolarFlareTheme {
                RequestStartupPermissions()
                SolarFlareNavHost()
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun RequestStartupPermissions() {
    val permissions = buildList {
        add(Manifest.permission.ACCESS_COARSE_LOCATION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
        // ACCESS_BACKGROUND_LOCATION must be requested separately, AFTER
        // coarse location is granted, per Play Store policy — not bundled
        // here. Do it from a dedicated settings/onboarding screen with a
        // clear rationale, once coarse location is confirmed granted.
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { /* no-op: worker checks permission state itself before using location */ }

    LaunchedEffect(Unit) {
        launcher.launch(permissions.toTypedArray())
    }
}

@androidx.compose.runtime.Composable
private fun SolarFlareNavHost() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(onOpenMap = { navController.navigate("map") })
        }
        composable("map") {
            SightingsMapScreen(
                sightings = emptyList(), // TODO: wire to Firestore-backed ViewModel
                onAddSighting = { navController.navigate("upload") },
                onMarkerClick = { /* TODO: show detail sheet */ },
            )
        }
        composable("upload") {
            UploadSightingScreen(
                onSubmit = { navController.popBackStack() },
                onCancel = { navController.popBackStack() },
            )
        }
    }
}
