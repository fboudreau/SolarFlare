package com.solarflare.app.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.Slider
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel
) {
    val context = LocalContext.current
    val displayName by viewModel.displayName.collectAsState()
    val kpThreshold by viewModel.kpThreshold.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()

    var nameInput by remember(displayName) { mutableStateOf(displayName) }
    var thresholdInput by remember(kpThreshold) { mutableStateOf(kpThreshold) }

    LaunchedEffect(Unit) {
        viewModel.loadProfile(context)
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
                modifier = Modifier.fillMaxWidth()
            )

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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.padding(end = 16.dp))
                }
                
                Button(
                    onClick = { viewModel.updateProfile(context, nameInput, thresholdInput) },
                    enabled = !isSaving && (nameInput.isNotBlank() && (nameInput != displayName || thresholdInput != kpThreshold))
                ) {
                    Text("Save")
                }
            }
        }
    }
}
