package com.indianservers.busdriver.utils

import android.content.Context
import android.location.LocationManager
import android.os.Build
import com.indianservers.busdriver.BuildConfig
import com.indianservers.busdriver.domain.model.BusLocation
import com.indianservers.busdriver.domain.model.GpsStatus
import com.indianservers.busdriver.domain.model.LocationValidationResult

object LocationUtils {
    private const val MAX_LOCATION_AGE_MILLIS = 2 * 60 * 1000L
    private const val MAX_ACCEPTABLE_ACCURACY_METERS = 100f
    private const val MAX_BUS_SPEED_METERS_PER_SECOND = 33.33f

    fun isValidLatitude(latitude: Double): Boolean = latitude in -90.0..90.0

    fun isValidLongitude(longitude: Double): Boolean = longitude in -180.0..180.0

    fun validateLocation(location: BusLocation): LocationValidationResult {
        if (!isValidLatitude(location.latitude)) {
            return LocationValidationResult.Invalid("Invalid latitude.")
        }
        if (!isValidLongitude(location.longitude)) {
            return LocationValidationResult.Invalid("Invalid longitude.")
        }
        if (location.latitude == 0.0 && location.longitude == 0.0) {
            return LocationValidationResult.Invalid("Invalid zero coordinate.")
        }
        if (location.accuracyMeters == null || location.accuracyMeters > MAX_ACCEPTABLE_ACCURACY_METERS) {
            return LocationValidationResult.Invalid("Location accuracy is too poor.")
        }
        if (System.currentTimeMillis() - location.recordedAtMillis > MAX_LOCATION_AGE_MILLIS) {
            return LocationValidationResult.Invalid("Location is too old.")
        }
        if ((location.speedMetersPerSecond ?: 0f) > MAX_BUS_SPEED_METERS_PER_SECOND) {
            return LocationValidationResult.Invalid("Location speed is unrealistic for a bus.")
        }
        if (location.provider == null && location.accuracyMeters > 50f) {
            return LocationValidationResult.Invalid("Location provider is unknown and accuracy is poor.")
        }
        if (location.isMockLocation && !BuildConfig.DEBUG && !BuildConfig.ALLOW_MOCK_LOCATION) {
            return LocationValidationResult.Invalid("Mock location is not allowed.")
        }
        return LocationValidationResult.Valid
    }

    fun calculateDistanceMeters(from: BusLocation, to: BusLocation): Float {
        val earthRadiusMeters = 6_371_000.0
        val fromLat = Math.toRadians(from.latitude)
        val toLat = Math.toRadians(to.latitude)
        val deltaLat = Math.toRadians(to.latitude - from.latitude)
        val deltaLon = Math.toRadians(to.longitude - from.longitude)
        val a = kotlin.math.sin(deltaLat / 2) * kotlin.math.sin(deltaLat / 2) +
            kotlin.math.cos(fromLat) * kotlin.math.cos(toLat) *
            kotlin.math.sin(deltaLon / 2) * kotlin.math.sin(deltaLon / 2)
        val c = 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
        return (earthRadiusMeters * c).toFloat()
    }

    fun formatLocation(location: BusLocation): String {
        return "${location.latitude}, ${location.longitude} (${location.accuracyMeters ?: "-"} m)"
    }

    fun getMovementStatus(location: BusLocation): String {
        val speed = location.speedMetersPerSecond ?: return "unknown"
        return if (speed < 1f) "stationary" else "moving"
    }

    fun getGpsStatus(context: Context): GpsStatus {
        val locationManager = context.getSystemService(LocationManager::class.java)
        val gpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        val networkEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        val locationEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            locationManager.isLocationEnabled
        } else {
            gpsEnabled || networkEnabled
        }
        return GpsStatus(
            isLocationEnabled = locationEnabled,
            isGpsProviderEnabled = gpsEnabled,
            isNetworkProviderEnabled = networkEnabled
        )
    }
}
