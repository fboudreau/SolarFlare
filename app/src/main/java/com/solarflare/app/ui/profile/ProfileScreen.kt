package com.solarflare.app.ui.profile

import androidx.compose.foundation.BorderStroke
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.solarflare.app.BuildConfig
import com.solarflare.app.notification.NotificationHelper
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val authStatus by viewModel.authStatus.collectAsState()
    val displayName by viewModel.displayName.collectAsState()
    val kpThreshold by viewModel.kpThreshold.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val error by viewModel.error.collectAsState()

    var nameInput by remember(displayName) { mutableStateOf(displayName) }
    var thresholdInput by remember(kpThreshold) { mutableStateOf(kpThreshold) }

    val credentialManager = remember { CredentialManager.create(context) }

    LaunchedEffect(Unit) {
        viewModel.loadProfile()
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Profile") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Personalize your sightings and comments by setting a display name.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.fillMaxWidth()
            )

            // Auth Section
            AuthSection(
                status = authStatus,
                onSignIn = {
                    val nonce = UUID.randomUUID().toString()
                    val googleIdOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                        .setNonce(nonce)
                        .setAutoSelectEnabled(true)
                        .build()

                    val request = GetCredentialRequest.Builder()
                        .addCredentialOption(googleIdOption)
                        .build()

                    scope.launch {
                        try {
                            android.util.Log.d("ProfileScreen", "Requesting credentials...")
                            val result = credentialManager.getCredential(context, request)
                            android.util.Log.d("ProfileScreen", "Credential result received")
                            val googleIdToken = GoogleIdTokenCredential.createFrom(result.credential.data).idToken
                            viewModel.signInWithGoogle(googleIdToken)
                        } catch (e: Exception) {
                            android.util.Log.e("ProfileScreen", "Credential Manager failed: ${e.message}", e)
                        }
                    }
                },
                onSignOut = { viewModel.signOut() }
            )

            error?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                label = { Text("Display Name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !isSaving
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Kp Alert Threshold: ${"%.1f".format(thresholdInput)}",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "You will be notified when the Kp index in your area reaches this value.",
                    style = MaterialTheme.typography.bodySmall
                )
                Slider(
                    value = thresholdInput,
                    onValueChange = { thresholdInput = it },
                    valueRange = 0f..9f,
                    steps = 8,
                    enabled = !isSaving
                )
            }

            val hasBackgroundLocation by viewModel.hasBackgroundLocation.collectAsState()
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (hasBackgroundLocation) Color(0xFF00E676).copy(alpha = 0.1f) 
                                     else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.1f)
                ),
                border = BorderStroke(0.5.dp, if (hasBackgroundLocation) Color(0xFF00E676) else MaterialTheme.colorScheme.error)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Background Alerts",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        Text(
                            text = if (hasBackgroundLocation) "Enabled" else "Disabled — requires 'Allow all the time' location access",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                    if (!hasBackgroundLocation) {
                        TextButton(onClick = {
                            val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = android.net.Uri.fromParts("package", context.packageName, null)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }) {
                            Text("FIX", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.padding(end = 16.dp))
                }
                
                Button(
                    onClick = { viewModel.updateProfile(nameInput, thresholdInput) },
                    enabled = !isSaving && (nameInput.isNotBlank() && (nameInput != displayName || thresholdInput != kpThreshold))
                ) {
                    Text("Save")
                }
            }
        }
    }
}

@Composable
private fun AuthSection(
    status: AuthStatus,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.4f)),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.2f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            when (val s = status) {
                is AuthStatus.Anonymous -> {
                    Text(
                        "GUEST MODE",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray
                    )
                    Text(
                        "Sign in to sync your sightings across devices.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    Button(
                        onClick = onSignIn,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("SIGN IN WITH GOOGLE")
                    }
                }
                is AuthStatus.Authenticated -> {
                    Text(
                        "SIGNED IN AS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        s.email,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White
                    )
                    if (s.name != null) {
                        Text(
                            s.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("SIGN OUT")
                    }
                }
                AuthStatus.Loading -> {
                    CircularProgressIndicator()
                }
            }
        }
    }
}
