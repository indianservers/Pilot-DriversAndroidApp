package com.indianservers.busdriver.ui.busconfig

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.indianservers.busdriver.R
import com.indianservers.busdriver.domain.model.BusConfig
import com.indianservers.busdriver.domain.model.BusType
import com.indianservers.busdriver.domain.model.TrackingMode
import com.indianservers.busdriver.ui.components.IconLabel

@Composable
fun BusConfigScreen(
    viewModel: BusConfigViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadBusConfig()
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Bus Configuration",
                style = MaterialTheme.typography.headlineMedium
            )

            uiState.error?.let {
                Text(text = it, color = MaterialTheme.colorScheme.error)
            }
            uiState.message?.let {
                Text(text = it, color = MaterialTheme.colorScheme.primary)
            }
            if (uiState.isFromCache) {
                Text(
                    text = "Server unavailable. Showing cached bus configuration if available.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (uiState.isLoading) {
                CircularProgressIndicator()
            }

            val config = uiState.editableBusConfig
            if (config == null) {
                Text(
                    text = "No bus configuration loaded yet.",
                    style = MaterialTheme.typography.bodyLarge
                )
            } else {
                ReadOnlySection(config)
                EditableSection(
                    config = config,
                    onBusNumberChanged = viewModel::onBusNumberChanged,
                    onCapacityChanged = viewModel::onCapacityChanged,
                    onDriverMobileChanged = viewModel::onDriverMobileChanged,
                    onHelperNameChanged = viewModel::onHelperNameChanged,
                    onHelperMobileChanged = viewModel::onHelperMobileChanged,
                    onEmergencyContactChanged = viewModel::onEmergencyContactChanged,
                    onMorningTripEnabledChanged = viewModel::onMorningTripEnabledChanged,
                    onEveningTripEnabledChanged = viewModel::onEveningTripEnabledChanged
                )
                EnumSection(
                    config = config,
                    onBusTypeChanged = viewModel::onBusTypeChanged,
                    onTrackingModeChanged = viewModel::onTrackingModeChanged
                )
                TrackingSection(
                    config = config,
                    onLocationIntervalChanged = viewModel::onLocationIntervalChanged,
                    onMinimumDistanceChanged = viewModel::onMinimumDistanceChanged,
                    onStationaryIntervalChanged = viewModel::onStationaryIntervalChanged,
                    onHeartbeatIntervalChanged = viewModel::onHeartbeatIntervalChanged
                )
                config.updatedAt?.let {
                    Text(text = "Last updated: $it", style = MaterialTheme.typography.bodyMedium)
                }
                if (uiState.hasUnsavedChanges) {
                    Text(text = "Unsaved changes", style = MaterialTheme.typography.bodyMedium)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = viewModel::refreshFromServer,
                    enabled = !uiState.isLoading && !uiState.isSaving,
                    modifier = Modifier.weight(1f)
                ) {
                    IconLabel(R.drawable.ic_refresh, "Refresh")
                }
                Button(
                    onClick = viewModel::saveConfig,
                    enabled = config != null && !uiState.isSaving && !uiState.isLoading,
                    modifier = Modifier.weight(1f)
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator()
                    } else {
                        IconLabel(R.drawable.ic_save, "Save")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = viewModel::resetChanges,
                    enabled = config != null && uiState.hasUnsavedChanges,
                    modifier = Modifier.weight(1f)
                ) {
                    IconLabel(R.drawable.ic_refresh, "Reset")
                }
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.weight(1f)
                ) {
                    IconLabel(R.drawable.ic_back, "Dashboard")
                }
            }
        }
    }
}

@Composable
private fun ReadOnlySection(config: BusConfig) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = "Assigned Bus", style = MaterialTheme.typography.titleMedium)
            DetailLine("School Code", config.schoolCode)
            DetailLine("Bus ID", config.busId)
            DetailLine("Route ID", config.routeId ?: "-")
            DetailLine("Route Name", config.routeName ?: "-")
            DetailLine("Driver ID", config.driverId ?: "-")
        }
    }
}

@Composable
private fun EditableSection(
    config: BusConfig,
    onBusNumberChanged: (String) -> Unit,
    onCapacityChanged: (String) -> Unit,
    onDriverMobileChanged: (String) -> Unit,
    onHelperNameChanged: (String) -> Unit,
    onHelperMobileChanged: (String) -> Unit,
    onEmergencyContactChanged: (String) -> Unit,
    onMorningTripEnabledChanged: (Boolean) -> Unit,
    onEveningTripEnabledChanged: (Boolean) -> Unit
) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = "Editable Details", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = config.busNumber,
                onValueChange = onBusNumberChanged,
                label = { Text("Bus Number") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = config.capacity?.toString().orEmpty(),
                onValueChange = onCapacityChanged,
                label = { Text("Capacity") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            OutlinedTextField(
                value = config.driverMobile.orEmpty(),
                onValueChange = onDriverMobileChanged,
                label = { Text("Driver Mobile") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
            OutlinedTextField(
                value = config.helperName.orEmpty(),
                onValueChange = onHelperNameChanged,
                label = { Text("Helper Name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = config.helperMobile.orEmpty(),
                onValueChange = onHelperMobileChanged,
                label = { Text("Helper Mobile") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
            OutlinedTextField(
                value = config.emergencyContact.orEmpty(),
                onValueChange = onEmergencyContactChanged,
                label = { Text("Emergency Contact") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
            ToggleLine("Morning Trip Enabled", config.morningTripEnabled, onMorningTripEnabledChanged)
            ToggleLine("Evening Trip Enabled", config.eveningTripEnabled, onEveningTripEnabledChanged)
        }
    }
}

@Composable
private fun EnumSection(
    config: BusConfig,
    onBusTypeChanged: (BusType) -> Unit,
    onTrackingModeChanged: (TrackingMode) -> Unit
) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = "Modes", style = MaterialTheme.typography.titleMedium)
            Text(text = "Bus Type")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BusType.entries.forEach { type ->
                    OutlinedButton(onClick = { onBusTypeChanged(type) }) {
                        Text(text = if (config.busType == type) "* ${type.name}" else type.name)
                    }
                }
            }
            Text(text = "Tracking Mode")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TrackingMode.entries.forEach { mode ->
                    OutlinedButton(onClick = { onTrackingModeChanged(mode) }) {
                        Text(text = if (config.trackingConfig.trackingMode == mode) "* ${mode.name}" else mode.name)
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackingSection(
    config: BusConfig,
    onLocationIntervalChanged: (String) -> Unit,
    onMinimumDistanceChanged: (String) -> Unit,
    onStationaryIntervalChanged: (String) -> Unit,
    onHeartbeatIntervalChanged: (String) -> Unit
) {
    val tracking = config.trackingConfig
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = "Tracking Config", style = MaterialTheme.typography.titleMedium)
            NumericField("Location Update Interval Seconds", tracking.locationUpdateIntervalSeconds, onLocationIntervalChanged)
            NumericField("Minimum Distance Meters", tracking.minimumDistanceMeters, onMinimumDistanceChanged)
            NumericField("Stationary Update Interval Seconds", tracking.stationaryUpdateIntervalSeconds, onStationaryIntervalChanged)
            NumericField("Heartbeat Interval Seconds", tracking.heartbeatIntervalSeconds, onHeartbeatIntervalChanged)
        }
    }
}

@Composable
private fun NumericField(label: String, value: Int, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value.toString(),
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    )
}

@Composable
private fun ToggleLine(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Text(text = "$label: $value", style = MaterialTheme.typography.bodyMedium)
}
