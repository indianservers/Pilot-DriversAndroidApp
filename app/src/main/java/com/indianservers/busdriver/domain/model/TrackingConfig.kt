package com.indianservers.busdriver.domain.model

data class TrackingConfig(
    val locationUpdateIntervalSeconds: Int,
    val minimumDistanceMeters: Int,
    val stationaryUpdateIntervalSeconds: Int,
    val heartbeatIntervalSeconds: Int,
    val trackingMode: TrackingMode
) {
    companion object {
        // Used by Phase 5 live location throttling.
        // Server-provided config must override local defaults.
        val Default = TrackingConfig(
            locationUpdateIntervalSeconds = 5,
            minimumDistanceMeters = 15,
            stationaryUpdateIntervalSeconds = 30,
            heartbeatIntervalSeconds = 60,
            trackingMode = TrackingMode.NORMAL
        )
    }
}
