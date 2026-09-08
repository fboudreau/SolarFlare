package com.solarflare.app.ui.home

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.solarflare.app.BuildConfig
import com.solarflare.app.data.model.SpaceWeatherSnapshot
import com.solarflare.app.data.network.NetworkModule
import com.solarflare.app.data.repository.SpaceWeatherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.withTimeoutOrNull

data class HomeUiState(
    val snapshot: SpaceWeatherSnapshot? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

class HomeViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository = NetworkModule.getSpaceWeatherRepository(application)
    
    private val _uiState = MutableStateFlow(
        HomeUiState(
            snapshot = NetworkModule.getSpaceWeatherRepository(application).getPersistedSnapshot(),
            isLoading = true
        )
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var refreshJob: kotlinx.coroutines.Job? = null

    private val lifecycleObserver = object : DefaultLifecycleObserver {
        override fun onStart(owner: LifecycleOwner) {
            // Re-fetch data whenever app returns to foreground, 
            // especially if we're in an error or loading state.
            if (_uiState.value.error != null || _uiState.value.snapshot == null) {
                refresh()
            }
        }
    }

    init {
        ProcessLifecycleOwner.get().lifecycle.addObserver(lifecycleObserver)
    }

    @SuppressLint("MissingPermission")
    fun refresh() {
        if (refreshJob?.isActive == true) return

        _isRefreshing.value = _uiState.value.snapshot != null
        if (_uiState.value.snapshot == null) {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        }

        refreshJob = viewModelScope.launch {
            try {
                val locationClient = LocationServices.getFusedLocationProviderClient(getApplication<Application>())
                val location = try {
                    val context = getApplication<Application>().applicationContext
                    val hasCoarse = androidx.core.content.ContextCompat.checkSelfPermission(
                        context, android.Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                    
                    if (hasCoarse) {
                        // Very fast check for last location
                        val last = locationClient.lastLocation.await()
                        last ?: withTimeoutOrNull(2000) { // Reduced to 2s
                            locationClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null).await()
                        }
                    } else null
                } catch (e: Exception) {
                    android.util.Log.e("HomeViewModel", "Location fetch failed", e)
                    null
                }

                // Initial snapshot (empty or from last successful fetch)
                if (_uiState.value.snapshot == null) {
                    _uiState.update { it.copy(snapshot = SpaceWeatherSnapshot(
                        kpIndex = 0.0,
                        kpTimeTag = "---",
                        solarWindSpeedKmS = null,
                        bzNanotesla = null,
                        plainLanguageSummary = "Checking satellites...",
                        auroraVisibilityBand = "Calculating bounds...",
                        cloudCover = null
                    )) }
                }
                _uiState.update { it.copy(isLoading = true) }

                // Parallel fetch with long-lived background jobs for slow connections
                viewModelScope.launch {
                    try {
                        withTimeoutOrNull(120000) { // 2 minutes
                            android.util.Log.d("HomeViewModel", "Background Fetching Kp...")
                            val kp = repository.getLatestKp()
                            val (minLat, summary) = repository.describeForKp(kp.kpIndex)
                            _uiState.update { it.copy(snapshot = it.snapshot?.copy(
                                kpIndex = kp.kpIndex, 
                                kpTimeTag = kp.timeTag,
                                auroraVisibilityBand = "Visible from ~${minLat.toInt()}° magnetic latitude and up"
                            )?.updatedSummary(summary)) }
                            android.util.Log.d("HomeViewModel", "Kp populated")
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("HomeViewModel", "Kp failed", e)
                    }
                }

                viewModelScope.launch {
                    try {
                        withTimeoutOrNull(120000) {
                            android.util.Log.d("HomeViewModel", "Background Fetching Solar Wind...")
                            val speed = repository.getLatestSolarWindSpeed()
                            if (speed != null) {
                                _uiState.update { it.copy(snapshot = it.snapshot?.copy(solarWindSpeedKmS = speed)) }
                            }
                            android.util.Log.d("HomeViewModel", "Wind populated")
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("HomeViewModel", "Wind failed", e)
                    }
                }

                viewModelScope.launch {
                    try {
                        withTimeoutOrNull(120000) {
                            android.util.Log.d("HomeViewModel", "Background Fetching Bz...")
                            val bz = repository.getLatestBz()
                            if (bz != null) {
                                _uiState.update { state ->
                                    val updated = state.snapshot?.copy(bzNanotesla = bz)
                                    val (minLat, summary) = repository.describeForKp(updated?.kpIndex ?: 0.0)
                                    state.copy(snapshot = updated?.updatedSummary(summary))
                                }
                            }
                            android.util.Log.d("HomeViewModel", "Bz populated")
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("HomeViewModel", "Bz failed", e)
                    }
                }

                viewModelScope.launch {
                    try {
                        if (location != null) {
                            withTimeoutOrNull(120000) {
                                android.util.Log.d("HomeViewModel", "Background Fetching Cloud Cover...")
                                val cloud = repository.getCloudCover(location.latitude, location.longitude, BuildConfig.WEATHER_API_KEY)
                                if (cloud != null) {
                                    _uiState.update { it.copy(snapshot = it.snapshot?.copy(cloudCover = cloud)) }
                                }
                                android.util.Log.d("HomeViewModel", "Clouds populated")
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("HomeViewModel", "Clouds failed", e)
                    }
                }

                // End initial loading state quickly so UI is interactive
                delay(2000)
                _uiState.update { it.copy(isLoading = false) }

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false, 
                    error = e.message ?: "Couldn't reach NOAA — check your connection"
                )
            } finally {
                _isRefreshing.value = false
            }
        }
    }
}
