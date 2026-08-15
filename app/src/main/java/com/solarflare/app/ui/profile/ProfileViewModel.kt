package com.solarflare.app.ui.profile

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.solarflare.app.data.repository.SightingRepository
import com.solarflare.app.work.KpAlertWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val repository: SightingRepository
) : ViewModel() {

    private val _displayName = MutableStateFlow("")
    val displayName = _displayName.asStateFlow()

    private val _kpThreshold = MutableStateFlow(5.0f)
    val kpThreshold = _kpThreshold.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()

    fun loadProfile(context: Context) {
        val userId = Firebase.auth.currentUser?.uid ?: return
        viewModelScope.launch {
            repository.getDisplayName(userId)?.let {
                _displayName.value = it
            }
        }
        
        val prefs = context.getSharedPreferences(KpAlertWorker.PREFS_NAME, Context.MODE_PRIVATE)
        _kpThreshold.value = prefs.getFloat(KpAlertWorker.KEY_KP_THRESHOLD, KpAlertWorker.DEFAULT_KP_THRESHOLD)
    }

    fun updateProfile(context: Context, name: String, threshold: Float) {
        _displayName.value = name
        _kpThreshold.value = threshold
        _isSaving.value = true
        
        val prefs = context.getSharedPreferences(KpAlertWorker.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(KpAlertWorker.KEY_KP_THRESHOLD, threshold).apply()

        viewModelScope.launch {
            repository.updateDisplayName(name)
            _isSaving.value = false
        }
    }
}
