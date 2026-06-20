package com.indianservers.busdriver.service.location

import android.Manifest
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import android.os.IBinder
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.indianservers.busdriver.domain.model.BusLocation
import com.indianservers.busdriver.domain.model.LocationTrackingStatus

class LocationForegroundService : Service() {
    private lateinit var fusedLocationProviderClient: FusedLocationProviderClient
    private lateinit var notificationManager: LocationNotificationManager

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.locations.forEach { location ->
                LocationUpdateManager.rawLocationFlow.tryEmit(location.toBusLocation())
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(this)
        notificationManager = LocationNotificationManager(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_LOCATION_TRACKING -> startTracking()
            ACTION_STOP_LOCATION_TRACKING -> stopTracking()
            else -> startTracking()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        removeLocationUpdates()
        super.onDestroy()
    }

    private fun startTracking() {
        startForeground(
            LocationNotificationManager.NOTIFICATION_ID,
            notificationManager.buildTrackingNotification()
        )

        if (!hasLocationPermission()) {
            LocationUpdateManager.trackingStatusFlow.value = LocationTrackingStatus.PERMISSION_REQUIRED
            stopSelf()
            return
        }

        try {
            val request = LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY,
                DEFAULT_INTERVAL_MILLIS
            )
                .setMinUpdateIntervalMillis(MIN_INTERVAL_MILLIS)
                .setMinUpdateDistanceMeters(DEFAULT_MIN_DISTANCE_METERS)
                .build()

            fusedLocationProviderClient.requestLocationUpdates(
                request,
                locationCallback,
                mainLooper
            )
            LocationUpdateManager.trackingStatusFlow.value = LocationTrackingStatus.RUNNING
        } catch (exception: SecurityException) {
            LocationUpdateManager.trackingStatusFlow.value = LocationTrackingStatus.PERMISSION_REQUIRED
            stopSelf()
        } catch (exception: Exception) {
            LocationUpdateManager.trackingStatusFlow.value = LocationTrackingStatus.ERROR
            stopSelf()
        }
    }

    private fun stopTracking() {
        removeLocationUpdates()
        LocationUpdateManager.trackingStatusFlow.value = LocationTrackingStatus.STOPPED
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun removeLocationUpdates() {
        if (::fusedLocationProviderClient.isInitialized) {
            fusedLocationProviderClient.removeLocationUpdates(locationCallback)
        }
    }

    private fun hasLocationPermission(): Boolean {
        return ActivityCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
    }

    private fun Location.toBusLocation(): BusLocation {
        return BusLocation(
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = if (hasAccuracy()) accuracy else null,
            speedMetersPerSecond = if (hasSpeed()) speed else null,
            bearingDegrees = if (hasBearing()) bearing else null,
            altitudeMeters = if (hasAltitude()) altitude else null,
            recordedAtMillis = time,
            provider = provider,
            isMockLocation = isMockLocationCompat()
        )
    }

    @Suppress("DEPRECATION")
    private fun Location.isMockLocationCompat(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            isMock
        } else {
            isFromMockProvider
        }
    }

    companion object {
        const val ACTION_START_LOCATION_TRACKING =
            "com.indianservers.busdriver.START_LOCATION_TRACKING"
        const val ACTION_STOP_LOCATION_TRACKING =
            "com.indianservers.busdriver.STOP_LOCATION_TRACKING"

        private const val DEFAULT_INTERVAL_MILLIS = 5_000L
        private const val MIN_INTERVAL_MILLIS = 3_000L
        private const val DEFAULT_MIN_DISTANCE_METERS = 15f
    }
}
