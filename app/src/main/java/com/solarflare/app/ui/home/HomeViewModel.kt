package com.solarflare.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.solarflare.app.data.model.SpaceWeatherSnapshot
import com.solarflare.app.data.network.NetworkModule
import com.solarflare.app.data.repository.SpaceWeatherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Loaded(val snapshot: SpaceWeatherSnapshot) : HomeUiState
    data class Error(val message: String) : HomeUiState
}

class HomeViewModel(
    private val repository: SpaceWeatherRepository = SpaceWeatherRepository(NetworkModule.noaaApi),
) : ViewModel() {

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _uiState.value = HomeUiState.Loading
        viewModelScope.launch {
            _uiState.value = try {
                HomeUiState.Loaded(repository.getSnapshot())
            } catch (e: Exception) {
                HomeUiState.Error(e.message ?: "Couldn't reach NOAA — check your connection")
            }
        }
    }
}
