package com.solarflare.app.ui.profile

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.solarflare.app.data.repository.SightingRepository
import com.solarflare.app.work.KpAlertWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

sealed interface AuthStatus {
    data object Anonymous : AuthStatus
    data class Authenticated(val email: String, val name: String?) : AuthStatus
    data object Loading : AuthStatus
}

class ProfileViewModel(
    private val repository: SightingRepository
) : ViewModel() {

    private val auth = Firebase.auth

    private val _authStatus = MutableStateFlow<AuthStatus>(AuthStatus.Loading)
    val authStatus = _authStatus.asStateFlow()

    private val _displayName = MutableStateFlow("")
    val displayName = _displayName.asStateFlow()

    private val _kpThreshold = MutableStateFlow(5.0f)
    val kpThreshold = _kpThreshold.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()

    init {
        updateAuthStatus()
    }

    private fun updateAuthStatus() {
        val user = auth.currentUser
        _authStatus.value = if (user == null || user.isAnonymous) {
            AuthStatus.Anonymous
        } else {
            AuthStatus.Authenticated(user.email ?: "", user.displayName)
        }
    }

    fun loadProfile(context: Context) {
        val userId = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            repository.getDisplayName(userId)?.let {
                _displayName.value = it
            }
        }
        
        val prefs = context.getSharedPreferences(KpAlertWorker.PREFS_NAME, Context.MODE_PRIVATE)
        _kpThreshold.value = prefs.getFloat(KpAlertWorker.KEY_KP_THRESHOLD, KpAlertWorker.DEFAULT_KP_THRESHOLD)
        updateAuthStatus()
    }

    fun signInWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        viewModelScope.launch {
            try {
                val currentUser = auth.currentUser
                if (currentUser != null && currentUser.isAnonymous) {
                    // Link the anonymous account with Google so sightings aren't lost
                    currentUser.linkWithCredential(credential).await()
                } else {
                    auth.signInWithCredential(credential).await()
                }
                updateAuthStatus()
            } catch (e: Exception) {
                // Handle error
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            auth.signOut()
            // Immediately sign back in anonymously to keep app working
            auth.signInAnonymously().await()
            updateAuthStatus()
        }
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
