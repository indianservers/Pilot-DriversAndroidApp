package com.indianservers.busdriver.ui.trip

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.indianservers.busdriver.R
import com.indianservers.busdriver.domain.model.TripType
import com.indianservers.busdriver.ui.components.IconLabel

@Composable
fun StartTripScreen(
    viewModel: StartTripViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var tripTypeMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.startedSuccessfully) {
        if (uiState.startedSuccessfully) onBack()
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = "Start Trip", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(16.dp))
            DetailLine("Driver", uiState.driverName ?: "-")
            DetailLine("Bus", uiState.busNumber ?: "-")
            DetailLine("Route", uiState.routeName ?: "-")
            DetailLine("Route ID", uiState.routeId ?: "-")
            DetailLine("Stops", uiState.routeStops ?: "-")
            DetailLine("Approx Time", uiState.routeApproximateTime ?: "-")
            DetailLine("Location Permission", if (uiState.hasPermission) "Granted" else "Required")
            DetailLine("GPS", if (uiState.gpsEnabled) "Enabled" else "Disabled")
            DetailLine(
                "Last Location",
                uiState.lastKnownLocation?.let { "${it.latitude}, ${it.longitude}" } ?: "-"
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = "Trip Type", style = MaterialTheme.typography.titleMedium)
            Button(onClick = { tripTypeMenuExpanded = true }) {
                IconLabel(R.drawable.ic_route, uiState.tripType.name)
            }
            DropdownMenu(
                expanded = tripTypeMenuExpanded,
                onDismissRequest = { tripTypeMenuExpanded = false }
            ) {
                TripType.entries.forEach { type ->
                    DropdownMenuItem(
                        text = { Text(type.name) },
                        onClick = {
                            viewModel.onTripTypeChanged(type)
                            tripTypeMenuExpanded = false
                        }
                    )
                }
            }
            uiState.error?.let {
                Spacer(modifier = Modifier.height(12.dp))
                Text(text = it, color = MaterialTheme.colorScheme.error)
            }
            uiState.message?.let {
                Spacer(modifier = Modifier.height(12.dp))
                Text(text = it, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = viewModel::startTrip,
                enabled = !uiState.isStarting,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconLabel(R.drawable.ic_start, if (uiState.isStarting) "Starting..." else "Start Trip")
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                IconLabel(R.drawable.ic_back, "Back")
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Text(text = "$label: $value", style = MaterialTheme.typography.bodyMedium)
}
