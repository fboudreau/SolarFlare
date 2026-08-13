package com.solarflare.app.ui.map

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.LocationServices
import com.solarflare.app.data.model.Sighting
import com.solarflare.app.data.repository.SightingRepository
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.tasks.await
import java.util.Locale

class MapViewModel(
    private val repository: SightingRepository
) : ViewModel() {

    val sightings: StateFlow<List<Sighting>> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(context: Context): LatLng? {
        return try {
            val locationClient = LocationServices.getFusedLocationProviderClient(context)
            val location = locationClient.lastLocation.await()
            location?.let { LatLng(it.latitude, it.longitude) }
        } catch (e: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    fun searchAddress(context: Context, query: String, onResult: (LatLng?) -> Unit) {
        val geocoder = Geocoder(context, Locale.getDefault())
        try {
            val addresses = geocoder.getFromLocationName(query, 1)
            if (addresses != null && addresses.isNotEmpty()) {
                val address = addresses[0]
                onResult(LatLng(address.latitude, address.longitude))
            } else {
                onResult(null)
            }
        } catch (e: Exception) {
            onResult(null)
        }
    }
}
