package com.solarflare.app.ui.upload

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Stub screen for capturing/picking a photo and posting it as a sighting.
 *
 * To finish this:
 * 1. Add a photo picker (ActivityResultContracts.PickVisualMedia or
 *    a CameraX capture flow).
 * 2. Grab current location via FusedLocationProviderClient (same as
 *    KpAlertWorker, but with a fresh high-accuracy fix here since the user
 *    is actively confirming "I'm here right now").
 * 3. Write a SightingEntity to Room immediately (synced = false) so the
 *    upload survives process death / offline capture.
 * 4. A WorkManager one-off worker uploads the image to Firebase Storage,
 *    then writes the Firestore doc, then marks the Room row synced = true.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadSightingScreen(
    onSubmit: () -> Unit,
    onCancel: () -> Unit,
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Report a sighting") }) },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Photo picker + location capture go here.")
            Button(onClick = onSubmit) { Text("Submit sighting") }
            Button(onClick = onCancel) { Text("Cancel") }
        }
    }
}
