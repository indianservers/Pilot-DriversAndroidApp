package com.indianservers.busdriver.utils

import com.indianservers.busdriver.domain.model.BroadcastDecision
import com.indianservers.busdriver.domain.model.BusLocation
import com.indianservers.busdriver.domain.model.TrackingConfig
import com.indianservers.busdriver.domain.model.TrackingMode

class LocationThrottler {
    fun shouldBroadcast(
        newLocation: BusLocation,
        lastSentLocation: BusLocation?,
        trackingConfig: TrackingConfig,
        isBroadcastingEnabled: Boolean,
        isNetworkConnected: Boolean,
        forceSend: Boolean = false,
        nowMillis: Long = System.currentTimeMillis()
    ): BroadcastDecision {
        val validation = LocationUtils.validateLocation(newLocation)
        if (validation is com.indianservers.busdriver.domain.model.LocationValidationResult.Invalid) {
            return BroadcastDecision.DoNotSend("Invalid location: ${validation.reason}")
        }
        if (forceSend) return BroadcastDecision.ShouldSend("Force send requested.")
        if (!isBroadcastingEnabled) return BroadcastDecision.DoNotSend("Broadcasting disabled.")
        if (!isNetworkConnected) return BroadcastDecision.DoNotSend("Network offline.")
        if (trackingConfig.trackingMode == TrackingMode.EMERGENCY) {
            val elapsed = lastSentLocation?.let { nowMillis - it.recordedAtMillis } ?: Long.MAX_VALUE
            return if (elapsed >= 1_000L) {
                BroadcastDecision.ShouldSend("Emergency mode.")
            } else {
                BroadcastDecision.DoNotSend("Throttled: emergency duplicate protection.")
            }
        }
        if (lastSentLocation == null) {
            return BroadcastDecision.ShouldSend("First valid location.")
        }

        val distance = LocationUtils.calculateDistanceMeters(lastSentLocation, newLocation)
        val isStationary = (newLocation.speedMetersPerSecond ?: 0f) < 1f && distance < trackingConfig.minimumDistanceMeters
        val thresholds = thresholdsFor(trackingConfig, isStationary)
        val elapsedMillis = nowMillis - lastSentLocation.recordedAtMillis
        val accuracyImproved = (lastSentLocation.accuracyMeters ?: 0f) > 50f &&
            (newLocation.accuracyMeters ?: Float.MAX_VALUE) <= 25f

        return when {
            accuracyImproved -> BroadcastDecision.ShouldSend("Accuracy improved significantly.")
            distance >= thresholds.distanceMeters -> {
                BroadcastDecision.ShouldSend("Distance threshold reached: ${distance.toInt()}m.")
            }
            elapsedMillis >= thresholds.intervalMillis -> {
                BroadcastDecision.ShouldSend("Time interval reached.")
            }
            else -> BroadcastDecision.DoNotSend(
                "Throttled: distance below ${thresholds.distanceMeters.toInt()}m and interval not reached."
            )
        }
    }

    private fun thresholdsFor(config: TrackingConfig, isStationary: Boolean): Thresholds {
        val baseIntervalSeconds = if (isStationary) {
            config.stationaryUpdateIntervalSeconds
        } else {
            config.locationUpdateIntervalSeconds
        }
        return when (config.trackingMode) {
            TrackingMode.NORMAL -> Thresholds(baseIntervalSeconds * 1000L, config.minimumDistanceMeters.toFloat())
            TrackingMode.LOW_POWER -> Thresholds(
                maxOf(baseIntervalSeconds, 15) * 1000L,
                maxOf(config.minimumDistanceMeters, 25).toFloat()
            )
            TrackingMode.HIGH_FREQUENCY -> Thresholds(
                minOf(baseIntervalSeconds, 5).coerceAtLeast(3) * 1000L,
                minOf(config.minimumDistanceMeters, 10).toFloat()
            )
            TrackingMode.EMERGENCY -> Thresholds(1_000L, 0f)
        }
    }

    private data class Thresholds(
        val intervalMillis: Long,
        val distanceMeters: Float
    )
}
