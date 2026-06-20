package com.indianservers.busdriver.utils

import com.indianservers.busdriver.domain.model.BusLocation
import com.indianservers.busdriver.domain.model.LocationValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationUtilsTest {
    private val now = System.currentTimeMillis()

    @Test
    fun validLatitudeAndLongitudePass() {
        assertTrue(LocationUtils.isValidLatitude(16.5062))
        assertTrue(LocationUtils.isValidLongitude(80.6480))
        assertEquals(LocationValidationResult.Valid, LocationUtils.validateLocation(location()))
    }

    @Test
    fun invalidLatitudeIsRejected() {
        assertTrue(LocationUtils.validateLocation(location(latitude = 91.0)) is LocationValidationResult.Invalid)
    }

    @Test
    fun invalidLongitudeIsRejected() {
        assertTrue(LocationUtils.validateLocation(location(longitude = 181.0)) is LocationValidationResult.Invalid)
    }

    @Test
    fun zeroCoordinateIsRejected() {
        assertTrue(LocationUtils.validateLocation(location(latitude = 0.0, longitude = 0.0)) is LocationValidationResult.Invalid)
    }

    @Test
    fun poorAccuracyIsRejected() {
        assertTrue(LocationUtils.validateLocation(location(accuracy = 101f)) is LocationValidationResult.Invalid)
    }

    @Test
    fun unrealisticBusSpeedIsRejected() {
        assertTrue(LocationUtils.validateLocation(location(speed = 34f)) is LocationValidationResult.Invalid)
    }

    @Test
    fun distanceCalculationIsReasonable() {
        val from = location(latitude = 16.5062, longitude = 80.6480)
        val to = location(latitude = 16.5065, longitude = 80.6485)
        val distance = LocationUtils.calculateDistanceMeters(from, to)
        assertTrue(distance in 50f..75f)
    }

    private fun location(
        latitude: Double = 16.5062,
        longitude: Double = 80.6480,
        accuracy: Float = 10f,
        speed: Float = 8f
    ): BusLocation {
        return BusLocation(
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = accuracy,
            speedMetersPerSecond = speed,
            bearingDegrees = null,
            altitudeMeters = null,
            recordedAtMillis = now,
            provider = "gps"
        )
    }
}
