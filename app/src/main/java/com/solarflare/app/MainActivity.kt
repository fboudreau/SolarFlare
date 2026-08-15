package com.solarflare.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.solarflare.app.data.db.AppDatabase
import com.solarflare.app.data.network.NetworkModule
import com.solarflare.app.data.repository.SightingRepository
import com.solarflare.app.data.repository.SpaceWeatherRepository
import com.solarflare.app.ui.home.HomeScreen
import com.solarflare.app.ui.map.MapViewModel
import com.solarflare.app.ui.map.SightingsMapScreen
import com.solarflare.app.ui.profile.ProfileScreen
import com.solarflare.app.ui.profile.ProfileViewModel
import com.solarflare.app.ui.splash.AuroraSplashScreen
import com.solarflare.app.ui.theme.SolarFlareTheme
import com.solarflare.app.ui.upload.UploadSightingScreen
import com.solarflare.app.ui.upload.UploadSightingViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        
        splashScreen.setKeepOnScreenCondition { false } 
        
        setContent {
            SolarFlareTheme {
                val showCustomSplash = androidx.compose.runtime.remember {
                    androidx.compose.runtime.mutableStateOf(true)
                }

                if (showCustomSplash.value) {
                    AuroraSplashScreen()
                    LaunchedEffect(Unit) {
                        delay(2000)
                        showCustomSplash.value = false
                    }
                } else {
                    RequestStartupPermissions()
                    
                    val navController = rememberNavController()
                    val navigateTo = intent.getStringExtra("navigate_to")
                    LaunchedEffect(navigateTo) {
                        if (navigateTo == "map") {
                            navController.navigate("map")
                        }
                    }
                    
                    MainAppContent(navController)
                }
            }
        }
    }
}

@Composable
private fun MainAppContent(navController: NavHostController) {
    Scaffold(
        bottomBar = {
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination
            
            // Hide bottom bar on upload screen
            if (currentDestination?.route != "upload") {
                NavigationBar {
                    NavigationBarItem(
                        icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                        label = { Text("Home") },
                        selected = currentDestination?.hierarchy?.any { it.route == "home" } == true,
                        onClick = {
                            navController.navigate("home") {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Filled.Place, contentDescription = null) },
                        label = { Text("Map") },
                        selected = currentDestination?.hierarchy?.any { it.route == "map" } == true,
                        onClick = {
                            navController.navigate("map") {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Filled.Person, contentDescription = null) },
                        label = { Text("Profile") },
                        selected = currentDestination?.hierarchy?.any { it.route == "profile" } == true,
                        onClick = {
                            navController.navigate("profile") {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        SolarFlareNavHost(navController, Modifier.padding(innerPadding))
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
private fun SolarFlareNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current.applicationContext
    val sightingRepository = remember {
        val database = AppDatabase.get(context)
        SightingRepository(database.sightingDao(), database.commentDao())
    }
    val spaceWeatherRepository = remember {
        SpaceWeatherRepository(NetworkModule.noaaApi, NetworkModule.weatherApi)
    }

    NavHost(
        navController = navController,
        startDestination = "home",
        modifier = modifier
    ) {
        composable("home") {
            HomeScreen()
        }
        composable("map") {
            val mapViewModel: MapViewModel = viewModel(
                factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return MapViewModel(sightingRepository) as T
                    }
                }
            )
            SightingsMapScreen(
                viewModel = mapViewModel,
                onAddSighting = { navController.navigate("upload") }
            )
        }
        composable("upload") {
            val uploadViewModel: UploadSightingViewModel = viewModel(
                factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return UploadSightingViewModel(sightingRepository, spaceWeatherRepository) as T
                    }
                }
            )
            UploadSightingScreen(
                viewModel = uploadViewModel,
                onSubmit = { navController.popBackStack() },
                onCancel = { navController.popBackStack() },
            )
        }
        composable("profile") {
            val profileViewModel: ProfileViewModel = viewModel(
                factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return ProfileViewModel(sightingRepository) as T
                    }
                }
            )
            ProfileScreen(viewModel = profileViewModel)
        }
    }
}
