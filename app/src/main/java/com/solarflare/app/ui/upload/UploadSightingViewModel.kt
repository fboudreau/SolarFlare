package com.solarflare.app.ui.upload

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.solarflare.app.data.model.Sighting
import com.solarflare.app.data.repository.SightingRepository
import com.solarflare.app.data.repository.SpaceWeatherRepository
import com.solarflare.app.util.PhotoUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.tasks.await
import java.util.UUID

class UploadSightingViewModel(
    private val sightingRepository: SightingRepository,
    private val spaceWeatherRepository: SpaceWeatherRepository
) : ViewModel() {

    private val _imageUri = MutableStateFlow<Uri?>(null)
    val imageUri = _imageUri.asStateFlow()

    private val _isUploading = MutableStateFlow(false)
    val isUploading = _isUploading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun setImage(uri: Uri?) {
        _imageUri.value = uri
        _errorMessage.value = null
    }

    @SuppressLint("MissingPermission")
    fun submitSighting(context: Context, onComplete: () -> Unit) {
        val uri = _imageUri.value ?: return
        _isUploading.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            try {
                // 1. COMPRESS (IO)
                val compressedData = withContext(Dispatchers.IO) {
                    PhotoUtils.compressImage(context, uri)
                } ?: return@launch
                
                // 2. GET CONTEXT
                val locationClient = LocationServices.getFusedLocationProviderClient(context)
                val location = locationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).await()
                val kpReading = spaceWeatherRepository.getLatestKp()
                val userId = Firebase.auth.currentUser?.uid ?: "anonymous"
                
                val sighting = Sighting(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    lat = location?.latitude ?: 0.0,
                    lng = location?.longitude ?: 0.0,
                    timestampMillis = System.currentTimeMillis(),
                    imageUrl = "", // Will be set by uploadSighting
                    kpAtCapture = kpReading.kpIndex
                )

                // 4. UPLOAD (IO is handled in repository)
                sightingRepository.uploadSighting(sighting, compressedData)
                
                withContext(Dispatchers.Main) {
                    onComplete()
                }
            } catch (e: com.google.firebase.FirebaseException) {
                _errorMessage.value = "Firebase error (${e.message}): Check if Storage/Firestore are created in console."
            } catch (e: Exception) {
                _errorMessage.value = "Upload failed: ${e.localizedMessage ?: "Check your connection"}"
            } finally {
                _isUploading.value = false
            }
        }
    }
}
