package com.solarflare.app.ui.upload

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.solarflare.app.data.model.Sighting
import com.solarflare.app.data.repository.SightingRepository
import com.solarflare.app.data.repository.SpaceWeatherRepository
import com.solarflare.app.util.PhotoUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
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

    fun setImage(uri: Uri?) {
        _imageUri.value = uri
    }

    @SuppressLint("MissingPermission")
    fun submitSighting(context: Context, onComplete: () -> Unit) {
        val uri = _imageUri.value ?: return
        _isUploading.value = true

        viewModelScope.launch(Dispatchers.IO) {
            try {
                // 1. COMPRESS: Turn the raw photo into a lightweight JPEG
                val compressedData = PhotoUtils.compressImage(context, uri) ?: return@launch
                
                // 2. GET CONTEXT: Location and Space Weather
                val locationClient = LocationServices.getFusedLocationProviderClient(context)
                val location = locationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).await()
                val kpReading = spaceWeatherRepository.getLatestKp()
                
                // 3. UPLOAD: This is where you'd call Firebase Storage
                // val storageRef = FirebaseStorage.getInstance().reference.child("sightings/${UUID.randomUUID()}.jpg")
                // val uploadTask = storageRef.putBytes(compressedData).await()
                // val downloadUrl = storageRef.downloadUrl.await()

                val sighting = Sighting(
                    id = UUID.randomUUID().toString(),
                    lat = location?.latitude ?: 0.0,
                    lng = location?.longitude ?: 0.0,
                    timestampMillis = System.currentTimeMillis(),
                    imageUrl = uri.toString(), // Swap for downloadUrl once Firebase is live
                    kpAtCapture = kpReading.kpIndex
                )

                // 4. PERSIST: Save metadata to Room (and eventually Firestore)
                sightingRepository.saveSighting(sighting, uri.toString())
                onComplete()
            } catch (e: Exception) {
                // TODO: Handle error
            } finally {
                _isUploading.value = false
            }
        }
    }
}
