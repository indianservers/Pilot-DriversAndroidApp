package com.indianservers.busdriver.service.location

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.ContextCompat

class LocationServiceController(
    private val context: Context
) {
    fun startService() {
        val intent = Intent(context, LocationForegroundService::class.java).apply {
            action = LocationForegroundService.ACTION_START_LOCATION_TRACKING
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun stopService() {
        val intent = Intent(context, LocationForegroundService::class.java).apply {
            action = LocationForegroundService.ACTION_STOP_LOCATION_TRACKING
        }
        context.startService(intent)
    }

    fun openLocationSettings() {
        val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
