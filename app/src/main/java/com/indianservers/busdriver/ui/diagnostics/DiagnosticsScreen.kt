package com.indianservers.busdriver.ui.diagnostics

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
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.indianservers.busdriver.R
import com.indianservers.busdriver.ui.components.IconLabel

@Composable
fun DiagnosticsScreen(
    viewModel: DiagnosticsViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val diagnostics = uiState.diagnostics

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Diagnostics", style = MaterialTheme.typography.headlineMedium)
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("API / Server", style = MaterialTheme.typography.titleMedium)
                    DetailLine("Base URL", diagnostics?.baseUrl ?: "-")
                    DetailLine("Health", diagnostics?.healthStatus?.name ?: "-")
                    DetailLine("Last Check", diagnostics?.lastCheckedAtMillis?.toString() ?: "-")
                    DetailLine("Server Time", diagnostics?.serverTime ?: "-")
                    DetailLine("API Version", diagnostics?.apiVersion ?: "-")
                    DetailLine("Environment", diagnostics?.environment ?: "-")
                    DetailLine("Latency", diagnostics?.latencyMs?.let { "$it ms" } ?: "-")
                    DetailLine("HTTP Code", diagnostics?.lastHttpCode?.toString() ?: "-")
                    DetailLine("Rate Limit Remaining", diagnostics?.rateLimitInfo?.remaining?.toString() ?: "-")
                    DetailLine("Rate Reset", diagnostics?.rateLimitInfo?.resetAfterSeconds?.let { "$it s" } ?: "-")
                }
            }
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Server Recommended Config", style = MaterialTheme.typography.titleMedium)
                    val config = diagnostics?.serverScalabilityProfile
                    DetailLine("Location Interval", config?.recommendedLocationIntervalSeconds?.toString() ?: "-")
                    DetailLine("Minimum Distance", config?.minimumDistanceMeters?.toString() ?: "-")
                    DetailLine("Batch Size", config?.batchSize?.toString() ?: "-")
                    DetailLine("Max Retry", config?.maxRetryCount?.toString() ?: "-")
                    DetailLine("Parent Delivery", config?.parentDeliveryMode ?: "-")
                    DetailLine("Latest Cache", config?.latestLocationCacheEnabled?.toString() ?: "-")
                }
            }
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Local App", style = MaterialTheme.typography.titleMedium)
                    DetailLine("Tracking Config", uiState.currentTrackingConfigSummary ?: "-")
                    DetailLine("Broadcasting", uiState.broadcastSummary ?: "-")
                    DetailLine("Pending Sync", uiState.syncSummary?.pendingCount?.toString() ?: "-")
                    DetailLine("Failed Sync", uiState.syncSummary?.failedCount?.toString() ?: "-")
                    DetailLine("Network Test", uiState.networkDiagnosticResult?.message ?: "-")
                    DetailLine("App Version", uiState.appVersion ?: "-")
                    DetailLine("Device Model", uiState.deviceModel ?: "-")
                    DetailLine("Device ID", uiState.deviceIdMasked ?: "-")
                }
            }
            uiState.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            uiState.message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = viewModel::runHealthCheck,
                    enabled = !uiState.isLoading,
                    modifier = Modifier.weight(1f)
                ) { IconLabel(R.drawable.ic_health, "Health Check") }
                OutlinedButton(
                    onClick = viewModel::testServerConnection,
                    enabled = !uiState.isLoading,
                    modifier = Modifier.weight(1f)
                ) { IconLabel(R.drawable.ic_sync, "Test Server") }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = viewModel::copyDiagnosticsSummary, modifier = Modifier.weight(1f)) {
                    IconLabel(R.drawable.ic_admin_message, "Copy")
                }
                OutlinedButton(onClick = viewModel::clearDiagnostics, modifier = Modifier.weight(1f)) {
                    IconLabel(R.drawable.ic_refresh, "Clear")
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                IconLabel(R.drawable.ic_back, "Back to Dashboard")
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Text("$label: $value", style = MaterialTheme.typography.bodyMedium)
}
