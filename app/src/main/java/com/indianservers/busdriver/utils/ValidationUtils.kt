package com.indianservers.busdriver.utils

import android.net.Uri
import com.indianservers.busdriver.domain.model.BusConfig
import com.indianservers.busdriver.domain.model.LoginCredentials
import com.indianservers.busdriver.domain.model.TripType

object ValidationUtils {
    fun normalizeBaseUrl(url: String): String {
        val trimmedUrl = url.trim()
        return if (trimmedUrl.endsWith("/")) trimmedUrl else "$trimmedUrl/"
    }

    fun isValidBaseUrl(url: String): Boolean = validateBaseUrl(url).isSuccess

    fun validateBaseUrl(url: String): Result<String> {
        val trimmedUrl = url.trim()
        if (trimmedUrl.isBlank()) {
            return Result.failure(IllegalArgumentException("API base URL must not be empty."))
        }

        if (!trimmedUrl.startsWith("http://") && !trimmedUrl.startsWith("https://")) {
            return Result.failure(
                IllegalArgumentException("API base URL must start with http:// or https://.")
            )
        }

        val normalizedUrl = normalizeBaseUrl(trimmedUrl)
        val uri = Uri.parse(normalizedUrl)
        val hasValidScheme = uri.scheme == "http" || uri.scheme == "https"
        val hasValidHost = !uri.host.isNullOrBlank()

        return if (hasValidScheme && hasValidHost) {
            Result.success(normalizedUrl)
        } else {
            Result.failure(IllegalArgumentException("Enter a valid API base URL."))
        }
    }

    fun validateLoginCredentials(
        schoolCode: String,
        username: String,
        password: String
    ): Result<LoginCredentials> {
        val trimmedSchoolCode = schoolCode.trim()
        val trimmedUsername = username.trim()

        if (trimmedSchoolCode.isBlank()) {
            return Result.failure(IllegalArgumentException("School code is required."))
        }

        if (trimmedUsername.isBlank()) {
            return Result.failure(IllegalArgumentException("Username or mobile number is required."))
        }

        if (password.isBlank()) {
            return Result.failure(IllegalArgumentException("Password is required."))
        }

        return Result.success(
            LoginCredentials(
                schoolCode = trimmedSchoolCode,
                username = trimmedUsername,
                password = password
            )
        )
    }

    fun validateBusConfig(config: BusConfig): Result<BusConfig> {
        if (config.busNumber.isBlank()) {
            return Result.failure(IllegalArgumentException("Bus number must not be empty."))
        }

        config.capacity?.let { capacity ->
            if (capacity !in 1..100) {
                return Result.failure(IllegalArgumentException("Capacity must be between 1 and 100."))
            }
        }

        if (!config.helperMobile.isNullOrBlank() && digitsOnly(config.helperMobile).length < 10) {
            return Result.failure(IllegalArgumentException("Helper mobile must contain at least 10 digits."))
        }

        if (!config.emergencyContact.isNullOrBlank() && digitsOnly(config.emergencyContact).length < 10) {
            return Result.failure(IllegalArgumentException("Emergency contact must contain at least 10 digits."))
        }

        val trackingConfig = config.trackingConfig
        if (trackingConfig.locationUpdateIntervalSeconds !in 3..60) {
            return Result.failure(IllegalArgumentException("Location update interval must be between 3 and 60 seconds."))
        }

        if (trackingConfig.minimumDistanceMeters !in 5..100) {
            return Result.failure(IllegalArgumentException("Minimum distance must be between 5 and 100 meters."))
        }

        if (trackingConfig.stationaryUpdateIntervalSeconds !in 15..300) {
            return Result.failure(IllegalArgumentException("Stationary update interval must be between 15 and 300 seconds."))
        }

        if (trackingConfig.heartbeatIntervalSeconds !in 30..300) {
            return Result.failure(IllegalArgumentException("Heartbeat interval must be between 30 and 300 seconds."))
        }

        if (!config.morningTripEnabled && !config.eveningTripEnabled) {
            return Result.failure(IllegalArgumentException("At least one trip must be enabled."))
        }

        return Result.success(config)
    }

    fun validateStartTripReadiness(
        isLoggedIn: Boolean,
        hasAssignedBus: Boolean,
        hasLocationPermission: Boolean,
        gpsEnabled: Boolean,
        hasActiveTrip: Boolean
    ): Result<Unit> {
        if (!isLoggedIn) return Result.failure(IllegalStateException("Please login before starting trip."))
        if (!hasAssignedBus) return Result.failure(IllegalStateException("No bus assigned. Please contact school/admin."))
        if (!hasLocationPermission) return Result.failure(IllegalStateException("Location permission is required before starting trip."))
        if (!gpsEnabled) return Result.failure(IllegalStateException("Please enable GPS before starting trip."))
        if (hasActiveTrip) return Result.failure(IllegalStateException("A trip is already active for this bus."))
        return Result.success(Unit)
    }

    fun validateTripType(type: TripType): Result<TripType> = Result.success(type)

    private fun digitsOnly(value: String): String = value.filter { it.isDigit() }
}
