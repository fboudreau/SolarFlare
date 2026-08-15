package com.solarflare.app.ui.home

import android.annotation.SuppressLint
import android.content.Context
import androidx.lifecycle.ViewModel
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Loaded(val snapshot: SpaceWeatherSnapshot) : HomeUiState
    data class Error(val message: String) : HomeUiState
}

class HomeViewModel(
    private val repository: SpaceWeatherRepository = SpaceWeatherRepository(NetworkModule.noaaApi, NetworkModule.weatherApi),
) : ViewModel() {

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init {
        refresh()
    }

    @SuppressLint("MissingPermission")
    fun refresh(context: Context? = null) {
        if (_uiState.value is HomeUiState.Loaded) {
            _isRefreshing.value = true
        } else {
            _uiState.value = HomeUiState.Loading
        }

        viewModelScope.launch {
            _uiState.value = try {
                var lat: Double? = null
                var lon: Double? = null
                
                if (context != null) {
                    try {
                        val locationClient = LocationServices.getFusedLocationProviderClient(context)
                        val location = locationClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null).await()
                        lat = location?.latitude
                        lon = location?.longitude
                    } catch (e: Exception) {
                        // Ignore location errors
                    }
                }

                // Weather API Key from BuildConfig
                HomeUiState.Loaded(repository.getSnapshot(lat, lon, BuildConfig.WEATHER_API_KEY))
            } catch (e: Exception) {
                HomeUiState.Error(e.message ?: "Couldn't reach NOAA — check your connection")
            } finally {
                _isRefreshing.value = false
            }
        }
    }
}
