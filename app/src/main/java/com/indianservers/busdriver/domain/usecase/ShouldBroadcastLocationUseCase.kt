package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.domain.model.BusLocation
import com.indianservers.busdriver.domain.model.TrackingConfig
import com.indianservers.busdriver.utils.LocationThrottler

class ShouldBroadcastLocationUseCase(
    private val locationThrottler: LocationThrottler
) {
    operator fun invoke(
        newLocation: BusLocation,
        lastSentLocation: BusLocation?,
        trackingConfig: TrackingConfig,
        isBroadcastingEnabled: Boolean,
        isNetworkConnected: Boolean,
        forceSend: Boolean = false,
        nowMillis: Long = System.currentTimeMillis()
    ) = locationThrottler.shouldBroadcast(
        newLocation = newLocation,
        lastSentLocation = lastSentLocation,
        trackingConfig = trackingConfig,
        isBroadcastingEnabled = isBroadcastingEnabled,
        isNetworkConnected = isNetworkConnected,
        forceSend = forceSend,
        nowMillis = nowMillis
    )
}
