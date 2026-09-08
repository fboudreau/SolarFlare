package com.solarflare.app.ui.profile

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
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
    application: Application,
    private val repository: SightingRepository
) : AndroidViewModel(application) {

    private val auth = Firebase.auth

    private val _authStatus = MutableStateFlow<AuthStatus>(AuthStatus.Loading)
    val authStatus = _authStatus.asStateFlow()

    private val _displayName = MutableStateFlow("")
    val displayName = _displayName.asStateFlow()

    private val _kpThreshold = MutableStateFlow(5.0f)
    val kpThreshold = _kpThreshold.asStateFlow()

    private val _hasBackgroundLocation = MutableStateFlow(false)
    val hasBackgroundLocation = _hasBackgroundLocation.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private val lifecycleObserver = object : DefaultLifecycleObserver {
        override fun onStart(owner: LifecycleOwner) {
            loadProfile()
        }
    }

    init {
        ProcessLifecycleOwner.get().lifecycle.addObserver(lifecycleObserver)
        updateAuthStatus()
    }

    override fun onCleared() {
        ProcessLifecycleOwner.get().lifecycle.removeObserver(lifecycleObserver)
        super.onCleared()
    }

    private fun updateAuthStatus() {
        val user = auth.currentUser
        _authStatus.value = if (user == null || user.isAnonymous) {
            AuthStatus.Anonymous
        } else {
            AuthStatus.Authenticated(user.email ?: "", user.displayName)
        }
    }

    fun loadProfile() {
        val context = getApplication<Application>().applicationContext
        val userId = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            repository.getDisplayName(userId)?.let {
                _displayName.value = it
            }
        }
        
        val prefs = context.getSharedPreferences(KpAlertWorker.PREFS_NAME, Context.MODE_PRIVATE)
        _kpThreshold.value = prefs.getFloat(KpAlertWorker.KEY_KP_THRESHOLD, KpAlertWorker.DEFAULT_KP_THRESHOLD)
        
        checkPermissions()
        updateAuthStatus()
    }

    fun checkPermissions() {
        val context = getApplication<Application>().applicationContext
        val hasBackground = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            androidx.core.content.ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        } else {
            true // Not required below Android 10
        }
        _hasBackgroundLocation.value = hasBackground
    }

    fun signInWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        _isSaving.value = true
        _error.value = null
        viewModelScope.launch {
            try {
                val currentUser = auth.currentUser
                android.util.Log.d("ProfileViewModel", "Current user: ${currentUser?.uid}, isAnonymous: ${currentUser?.isAnonymous}")
                
                if (currentUser != null && currentUser.isAnonymous) {
                    try {
                        android.util.Log.d("ProfileViewModel", "Attempting to link anonymous account...")
                        currentUser.linkWithCredential(credential).await()
                        android.util.Log.d("ProfileViewModel", "Linking successful")
                    } catch (e: com.google.firebase.auth.FirebaseAuthUserCollisionException) {
                        android.util.Log.w("ProfileViewModel", "Google account already in use, signing in directly instead")
                        auth.signInWithCredential(credential).await()
                    }
                } else {
                    android.util.Log.d("ProfileViewModel", "Signing in directly with credential...")
                    auth.signInWithCredential(credential).await()
                }
                updateAuthStatus()
            } catch (e: Exception) {
                android.util.Log.e("ProfileViewModel", "Authentication error", e)
                _error.value = "Sign-in failed: ${e.localizedMessage}"
            } finally {
                _isSaving.value = false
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

    fun updateProfile(name: String, threshold: Float) {
        val context = getApplication<Application>().applicationContext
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
