package com.indianservers.busdriver.utils

import com.indianservers.busdriver.domain.model.SafetyEventType
import org.junit.Assert.assertTrue
import org.junit.Test

class SafetyValidationUtilsTest {
    @Test
    fun emergencyValid() {
        val result = SafetyValidationUtils.validateSafetyEvent(
            isLoggedIn = true,
            hasAssignedBus = true,
            type = SafetyEventType.ACCIDENT,
            message = null
        )
        assertTrue(result.isSuccess)
    }

    @Test
    fun otherEventRequiresMessage() {
        val result = SafetyValidationUtils.validateSafetyEvent(
            isLoggedIn = true,
            hasAssignedBus = true,
            type = SafetyEventType.OTHER,
            message = ""
        )
        assertTrue(result.isFailure)
    }

    @Test
    fun standardEmergencyCanUseEmptyMessage() {
        val result = SafetyValidationUtils.validateSafetyEvent(
            isLoggedIn = true,
            hasAssignedBus = true,
            type = SafetyEventType.BREAKDOWN,
            message = null
        )
        assertTrue(result.isSuccess)
    }

    @Test
    fun longMessageFails() {
        val result = SafetyValidationUtils.validateSafetyEvent(
            isLoggedIn = true,
            hasAssignedBus = true,
            type = SafetyEventType.TRAFFIC_DELAY,
            message = "x".repeat(501)
        )
        assertTrue(result.isFailure)
    }

    @Test
    fun statusUpdateValid() {
        val result = SafetyValidationUtils.validateSafetyEvent(
            isLoggedIn = true,
            hasAssignedBus = true,
            type = SafetyEventType.TRAFFIC_DELAY,
            message = "Traffic moving slowly."
        )
        assertTrue(result.isSuccess)
    }

    @Test
    fun missingLoginOrBusFails() {
        assertTrue(
            SafetyValidationUtils.validateSafetyEvent(false, true, SafetyEventType.BREAKDOWN, null).isFailure
        )
        assertTrue(
            SafetyValidationUtils.validateSafetyEvent(true, false, SafetyEventType.BREAKDOWN, null).isFailure
        )
    }
}
