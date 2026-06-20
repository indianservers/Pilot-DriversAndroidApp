package com.indianservers.busdriver.ui.safety

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.indianservers.busdriver.R
import com.indianservers.busdriver.domain.model.SafetyEventType
import com.indianservers.busdriver.ui.components.IconLabel

@Composable
fun SafetyScreen(
    viewModel: SafetyViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var showConfirm by remember { mutableStateOf(false) }
    val needsConfirm = uiState.selectedEventType == SafetyEventType.ACCIDENT ||
        uiState.selectedEventType == SafetyEventType.MEDICAL

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            confirmButton = {
                Button(onClick = {
                    showConfirm = false
                    viewModel.sendEmergency()
                }) { IconLabel(R.drawable.ic_emergency, "Send") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showConfirm = false }) { IconLabel(R.drawable.ic_back, "Cancel") }
            },
            title = { Text("Confirm emergency") },
            text = { Text("Send this safety alert to admin now?") }
        )
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Safety / Emergency", style = MaterialTheme.typography.headlineMedium)
            SafetyQuickActions(uiState.selectedEventType, viewModel::selectEventType)
            OutlinedTextField(
                value = uiState.message,
                onValueChange = viewModel::onMessageChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Message / Note") },
                minLines = 3
            )
            Text("Location: ${uiState.lastKnownLocationText ?: "-"}")
            Text("Trip: ${uiState.tripStatusText ?: "-"}")
            Text("Server Trip ID: ${uiState.serverTripId ?: "-"}")
            Text("Network: ${if (uiState.networkConnected) "Connected" else "Offline"}")
            if (!uiState.networkConnected) {
                Text("Event will be saved and synced when internet returns.")
            }
            Text("Pending Safety Events: ${uiState.pendingSafetyCount}")
            Text("Failed Safety Events: ${uiState.failedSafetyCount}")
            uiState.latestSafetyEvent?.let {
                Text("Last Event: ${it.eventType} / ${it.status} / ${it.recordedAt}")
                it.message?.let { message -> Text("Last Message: $message") }
            }
            uiState.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            uiState.successMessage?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { if (needsConfirm) showConfirm = true else viewModel.sendEmergency() },
                    enabled = !uiState.isSending,
                    modifier = Modifier.weight(1f)
                ) { IconLabel(R.drawable.ic_emergency, "Send Alert") }
                OutlinedButton(
                    onClick = viewModel::sendStatusUpdate,
                    enabled = !uiState.isSending,
                    modifier = Modifier.weight(1f)
                ) { IconLabel(R.drawable.ic_health, "Send Status") }
            }
            OutlinedButton(
                onClick = viewModel::syncPendingSafetyEvents,
                enabled = !uiState.isLoading,
                modifier = Modifier.fillMaxWidth()
            ) { IconLabel(R.drawable.ic_sync, "Sync Pending Safety Events") }
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                IconLabel(R.drawable.ic_back, "Back")
            }
        }
    }
}
