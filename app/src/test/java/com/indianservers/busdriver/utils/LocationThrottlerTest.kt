package com.indianservers.busdriver.utils

import com.indianservers.busdriver.domain.model.BroadcastDecision
import com.indianservers.busdriver.domain.model.BusLocation
import com.indianservers.busdriver.domain.model.TrackingConfig
import com.indianservers.busdriver.domain.model.TrackingMode
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationThrottlerTest {
    private val throttler = LocationThrottler()
    private val now = System.currentTimeMillis()
    private val config = TrackingConfig.Default

    @Test
    fun firstLocationShouldSend() {
        val decision = throttler.shouldBroadcast(validLocation(now), null, config, true, true, nowMillis = now)
        assertTrue(decision is BroadcastDecision.ShouldSend)
    }

    @Test
    fun broadcastingDisabledShouldNotSend() {
        val decision = throttler.shouldBroadcast(validLocation(now), null, config, false, true, nowMillis = now)
        assertTrue(decision is BroadcastDecision.DoNotSend)
    }

    @Test
    fun networkOfflineShouldNotSend() {
        val decision = throttler.shouldBroadcast(validLocation(now), null, config, true, false, nowMillis = now)
        assertTrue(decision is BroadcastDecision.DoNotSend)
    }

    @Test
    fun sameLocationUnderDistanceAndTimeThresholdShouldNotSend() {
        val last = validLocation(now - 1_000)
        val decision = throttler.shouldBroadcast(validLocation(now), last, config, true, true, nowMillis = now)
        assertTrue(decision is BroadcastDecision.DoNotSend)
    }

    @Test
    fun distanceAboveThresholdShouldSend() {
        val last = validLocation(now - 1_000, latitude = 16.5062, longitude = 80.6480)
        val next = validLocation(now, latitude = 16.5065, longitude = 80.6485)
        val decision = throttler.shouldBroadcast(next, last, config, true, true, nowMillis = now)
        assertTrue(decision is BroadcastDecision.ShouldSend)
    }

    @Test
    fun timeAboveIntervalShouldSend() {
        val last = validLocation(now - 6_000)
        val next = validLocation(now)
        val decision = throttler.shouldBroadcast(next, last, config, true, true, nowMillis = now)
        assertTrue(decision is BroadcastDecision.ShouldSend)
    }

    @Test
    fun stationaryUsesStationaryInterval() {
        val last = validLocation(now - 10_000, speed = 0f)
        val next = validLocation(now, speed = 0f)
        val decision = throttler.shouldBroadcast(next, last, config, true, true, nowMillis = now)
        assertTrue(decision is BroadcastDecision.DoNotSend)
    }

    @Test
    fun lowPowerIncreasesIntervalAndDistance() {
        val lowPower = config.copy(trackingMode = TrackingMode.LOW_POWER)
        val last = validLocation(now - 10_000)
        val next = validLocation(now)
        val decision = throttler.shouldBroadcast(next, last, lowPower, true, true, nowMillis = now)
        assertTrue(decision is BroadcastDecision.DoNotSend)
    }

    @Test
    fun highFrequencyLowersInterval() {
        val highFrequency = config.copy(locationUpdateIntervalSeconds = 10, trackingMode = TrackingMode.HIGH_FREQUENCY)
        val last = validLocation(now - 5_000)
        val next = validLocation(now)
        val decision = throttler.shouldBroadcast(next, last, highFrequency, true, true, nowMillis = now)
        assertTrue(decision is BroadcastDecision.ShouldSend)
    }

    @Test
    fun emergencySendsImmediately() {
        val emergency = config.copy(trackingMode = TrackingMode.EMERGENCY)
        val last = validLocation(now - 2_000)
        val next = validLocation(now)
        val decision = throttler.shouldBroadcast(next, last, emergency, true, true, nowMillis = now)
        assertTrue(decision is BroadcastDecision.ShouldSend)
    }

    @Test
    fun poorAccuracyShouldNotSend() {
        val decision = throttler.shouldBroadcast(
            validLocation(now).copy(accuracyMeters = 150f),
            null,
            config,
            true,
            true,
            nowMillis = now
        )
        assertTrue(decision is BroadcastDecision.DoNotSend)
    }

    @Test
    fun forceSendShouldSendValidLocation() {
        val decision = throttler.shouldBroadcast(
            validLocation(now),
            validLocation(now - 1_000),
            config,
            true,
            true,
            forceSend = true,
            nowMillis = now
        )
        assertTrue(decision is BroadcastDecision.ShouldSend)
    }

    private fun validLocation(
        recordedAt: Long,
        latitude: Double = 16.5062,
        longitude: Double = 80.6480,
        speed: Float = 5f
    ): BusLocation {
        return BusLocation(
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = 10f,
            speedMetersPerSecond = speed,
            bearingDegrees = null,
            altitudeMeters = null,
            recordedAtMillis = recordedAt,
            provider = "gps"
        )
    }
}
