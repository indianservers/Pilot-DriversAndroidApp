package com.indianservers.busdriver.ui.trip

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.indianservers.busdriver.R
import com.indianservers.busdriver.domain.model.TripStatus
import com.indianservers.busdriver.ui.components.IconLabel

@Composable
fun TripControls(
    tripStatus: TripStatus,
    isActionInProgress: Boolean,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onStart,
            enabled = tripStatus == TripStatus.NOT_STARTED && !isActionInProgress,
            modifier = Modifier.weight(1f)
        ) { IconLabel(R.drawable.ic_start, "Start") }
        OutlinedButton(
            onClick = onPause,
            enabled = tripStatus == TripStatus.RUNNING && !isActionInProgress,
            modifier = Modifier.weight(1f)
        ) { IconLabel(R.drawable.ic_pause, "Pause") }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = onResume,
            enabled = tripStatus == TripStatus.PAUSED && !isActionInProgress,
            modifier = Modifier.weight(1f)
        ) { IconLabel(R.drawable.ic_start, "Resume") }
        OutlinedButton(
            onClick = onStop,
            enabled = (tripStatus == TripStatus.RUNNING || tripStatus == TripStatus.PAUSED) && !isActionInProgress,
            modifier = Modifier.weight(1f)
        ) { IconLabel(R.drawable.ic_stop, "Stop") }
    }
}
