package com.indianservers.busdriver.utils

import com.indianservers.busdriver.domain.model.BusLocation
import com.indianservers.busdriver.domain.model.LocationBroadcastPayload
import org.junit.Assert.assertTrue
import org.junit.Test

class PayloadSizeUtilsTest {
    @Test
    fun estimatesCompactLocationPayloadUnderOneKb() {
        val payload = LocationBroadcastPayload(
            schoolCode = "ABC123",
            busId = "BUS001",
            routeId = "ROUTE01",
            driverId = "D001",
            tripId = "TRIP001",
            location = BusLocation(
                latitude = 16.5062,
                longitude = 80.6480,
                accuracyMeters = 12f,
                speedMetersPerSecond = 8f,
                bearingDegrees = 180f,
                altitudeMeters = 25.0,
                recordedAtMillis = 1_777_777_777L,
                provider = "gps"
            ),
            sequenceNo = 10L,
            batteryPercent = 80,
            networkType = "MOBILE",
            movementStatus = "moving"
        )

        assertTrue(PayloadSizeUtils.estimateLocationPayloadBytes(payload) < 1_024L)
        assertTrue(PayloadSizeUtils.estimateBatchPayloadBytes(50, 900L) < 50_000L)
    }
}
