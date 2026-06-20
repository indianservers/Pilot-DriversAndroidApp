package com.indianservers.busdriver.ui.safety

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.indianservers.busdriver.R
import com.indianservers.busdriver.domain.model.SafetyEventType
import com.indianservers.busdriver.ui.components.IconLabel

@Composable
fun SafetyQuickActions(
    selected: SafetyEventType?,
    onSelect: (SafetyEventType) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickButton(SafetyEventType.BREAKDOWN, selected, onSelect, Modifier.weight(1f))
            QuickButton(SafetyEventType.ACCIDENT, selected, onSelect, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickButton(SafetyEventType.MEDICAL, selected, onSelect, Modifier.weight(1f))
            QuickButton(SafetyEventType.ROUTE_BLOCKED, selected, onSelect, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickButton(SafetyEventType.TRAFFIC_DELAY, selected, onSelect, Modifier.weight(1f))
            QuickButton(SafetyEventType.POLICE_CHECK, selected, onSelect, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickButton(SafetyEventType.WEATHER_DELAY, selected, onSelect, Modifier.weight(1f))
            QuickButton(SafetyEventType.OTHER, selected, onSelect, Modifier.weight(1f))
        }
    }
}

@Composable
private fun QuickButton(
    type: SafetyEventType,
    selected: SafetyEventType?,
    onSelect: (SafetyEventType) -> Unit,
    modifier: Modifier
) {
    val label = when (type) {
        SafetyEventType.BREAKDOWN -> "Breakdown"
        SafetyEventType.ACCIDENT -> "Accident"
        SafetyEventType.MEDICAL -> "Medical"
        SafetyEventType.ROUTE_BLOCKED -> "Route Blocked"
        SafetyEventType.TRAFFIC_DELAY -> "Traffic Delay"
        SafetyEventType.POLICE_CHECK -> "Police Check"
        SafetyEventType.WEATHER_DELAY -> "Weather"
        SafetyEventType.OTHER -> "Other"
    }
    val icon = when (type) {
        SafetyEventType.ACCIDENT,
        SafetyEventType.MEDICAL,
        SafetyEventType.BREAKDOWN -> R.drawable.ic_emergency
        SafetyEventType.ROUTE_BLOCKED,
        SafetyEventType.TRAFFIC_DELAY,
        SafetyEventType.POLICE_CHECK,
        SafetyEventType.WEATHER_DELAY -> R.drawable.ic_route
        SafetyEventType.OTHER -> R.drawable.ic_admin_message
    }
    if (selected == type) {
        Button(onClick = { onSelect(type) }, modifier = modifier) { IconLabel(icon, label) }
    } else {
        OutlinedButton(onClick = { onSelect(type) }, modifier = modifier) { IconLabel(icon, label) }
    }
}
