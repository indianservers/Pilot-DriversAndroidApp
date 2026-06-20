package com.indianservers.busdriver.ui.settings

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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.indianservers.busdriver.R
import com.indianservers.busdriver.ui.components.IconLabel

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Server Settings",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "Current saved API URL",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = uiState.currentBaseUrl,
                style = MaterialTheme.typography.bodyMedium
            )
            OutlinedTextField(
                value = uiState.editableBaseUrl,
                onValueChange = viewModel::onUrlChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = "API Base URL") },
                singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = KeyboardType.Uri
                ),
                isError = uiState.error != null
            )
            uiState.error?.let { error ->
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            uiState.message?.let { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = viewModel::saveBaseUrl,
                    enabled = !uiState.isSaving,
                    modifier = Modifier.weight(1f)
                ) {
                    IconLabel(R.drawable.ic_save, "Save")
                }
                OutlinedButton(
                    onClick = viewModel::resetBaseUrl,
                    enabled = !uiState.isSaving,
                    modifier = Modifier.weight(1f)
                ) {
                    IconLabel(R.drawable.ic_refresh, "Reset")
                }
            }

            Text(
                text = "Route Setup",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Saved route details stay the same every trip until you update them here.",
                style = MaterialTheme.typography.bodyMedium
            )
            OutlinedTextField(
                value = uiState.routeId,
                onValueChange = viewModel::onRouteIdChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Route ID / Code") },
                singleLine = true
            )
            OutlinedTextField(
                value = uiState.routeName,
                onValueChange = viewModel::onRouteNameChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Route Name") },
                singleLine = true
            )
            OutlinedTextField(
                value = uiState.routeStops,
                onValueChange = viewModel::onRouteStopsChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Stops") },
                minLines = 2
            )
            OutlinedTextField(
                value = uiState.routeApproximateTime,
                onValueChange = viewModel::onRouteApproximateTimeChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Approx Time") },
                singleLine = true
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = viewModel::saveRouteProfile,
                    enabled = !uiState.isSavingRoute,
                    modifier = Modifier.weight(1f)
                ) {
                    IconLabel(R.drawable.ic_save, "Save Route")
                }
                OutlinedButton(
                    onClick = viewModel::clearRouteProfile,
                    enabled = !uiState.isSavingRoute,
                    modifier = Modifier.weight(1f)
                ) {
                    IconLabel(R.drawable.ic_refresh, "Clear")
                }
            }

            Text(
                text = "Server Connection Test",
                style = MaterialTheme.typography.titleMedium
            )
            DetailLine("Health", uiState.apiHealthStatus.name)
            DetailLine("Last Checked", uiState.lastHealthCheckedAtMillis?.toString() ?: "-")
            DetailLine("Latency", uiState.latencyMs?.let { "$it ms" } ?: "-")
            DetailLine("Message", uiState.healthMessage ?: "-")
            DetailLine("API Version", uiState.apiVersion ?: "-")
            DetailLine("Environment", uiState.serverEnvironment ?: "-")
            DetailLine("Rate Remaining", uiState.rateLimitRemaining?.toString() ?: "-")
            uiState.diagnosticsError?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Button(
                onClick = viewModel::testServerConnection,
                enabled = !uiState.isSaving && !uiState.isTestingConnection,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconLabel(R.drawable.ic_health, if (uiState.isTestingConnection) "Testing..." else "Test Server Connection")
            }
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconLabel(R.drawable.ic_back, "Back")
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Text(text = "$label: $value", style = MaterialTheme.typography.bodyMedium)
}
