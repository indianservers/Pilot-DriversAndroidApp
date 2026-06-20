package com.indianservers.busdriver.utils

import com.indianservers.busdriver.domain.model.BusConfig
import com.indianservers.busdriver.domain.model.BusType
import com.indianservers.busdriver.domain.model.TrackingConfig
import com.indianservers.busdriver.domain.model.TrackingMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidationUtilsTest {
    @Test
    fun validBaseUrlPasses() {
        assertTrue(ValidationUtils.validateBaseUrl("https://indianservers.com/busapi/").isSuccess)
    }

    @Test
    fun baseUrlIsNormalizedWithTrailingSlash() {
        assertEquals(
            "https://indianservers.com/busapi/",
            ValidationUtils.validateBaseUrl("https://indianservers.com/busapi").getOrThrow()
        )
    }

    @Test
    fun invalidBaseUrlIsRejected() {
        assertTrue(ValidationUtils.validateBaseUrl("indianservers").isFailure)
        assertTrue(ValidationUtils.validateBaseUrl("").isFailure)
    }

    @Test
    fun loginCredentialsRequireAllFields() {
        assertTrue(ValidationUtils.validateLoginCredentials("SCH", "driver", "secret").isSuccess)
        assertTrue(ValidationUtils.validateLoginCredentials("", "driver", "secret").isFailure)
        assertTrue(ValidationUtils.validateLoginCredentials("SCH", "", "secret").isFailure)
        assertTrue(ValidationUtils.validateLoginCredentials("SCH", "driver", "").isFailure)
    }

    @Test
    fun busConfigValidationChecksCapacityAndTripAvailability() {
        assertTrue(ValidationUtils.validateBusConfig(validBusConfig()).isSuccess)
        assertTrue(ValidationUtils.validateBusConfig(validBusConfig().copy(capacity = 0)).isFailure)
        assertTrue(
            ValidationUtils.validateBusConfig(
                validBusConfig().copy(morningTripEnabled = false, eveningTripEnabled = false)
            ).isFailure
        )
    }

    @Test
    fun startTripReadinessRequiresLoginBusPermissionAndGps() {
        assertTrue(
            ValidationUtils.validateStartTripReadiness(
                isLoggedIn = true,
                hasAssignedBus = true,
                hasLocationPermission = true,
                gpsEnabled = true,
                hasActiveTrip = false
            ).isSuccess
        )
        assertTrue(ValidationUtils.validateStartTripReadiness(false, true, true, true, false).isFailure)
        assertTrue(ValidationUtils.validateStartTripReadiness(true, false, true, true, false).isFailure)
        assertTrue(ValidationUtils.validateStartTripReadiness(true, true, false, true, false).isFailure)
        assertTrue(ValidationUtils.validateStartTripReadiness(true, true, true, false, false).isFailure)
        assertTrue(ValidationUtils.validateStartTripReadiness(true, true, true, true, true).isFailure)
    }

    private fun validBusConfig(): BusConfig {
        return BusConfig(
            schoolCode = "SCH",
            busId = "BUS1",
            busNumber = "AP01AB1234",
            routeId = "R1",
            routeName = "Main",
            capacity = 40,
            busType = BusType.SCHOOL_BUS,
            driverId = "D1",
            driverMobile = "9999999999",
            helperName = "Helper",
            helperMobile = "9999999998",
            emergencyContact = "9999999997",
            morningTripEnabled = true,
            eveningTripEnabled = true,
            trackingConfig = TrackingConfig.Default.copy(trackingMode = TrackingMode.NORMAL),
            updatedAt = null
        )
    }
}
