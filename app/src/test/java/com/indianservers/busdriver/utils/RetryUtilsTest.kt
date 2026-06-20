package com.indianservers.busdriver.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class RetryUtilsTest {
    @Test
    fun backoffUsesExpectedPhase7Delays() {
        assertEquals(30_000L, RetryUtils.calculateBackoffDelayMillis(0))
        assertEquals(60_000L, RetryUtils.calculateBackoffDelayMillis(1))
        assertEquals(300_000L, RetryUtils.calculateBackoffDelayMillis(2))
        assertEquals(900_000L, RetryUtils.calculateBackoffDelayMillis(3))
        assertEquals(1_800_000L, RetryUtils.calculateBackoffDelayMillis(4))
        assertEquals(1_800_000L, RetryUtils.calculateBackoffDelayMillis(99))
    }

    @Test
    fun negativeRetryCountUsesFirstDelay() {
        assertEquals(30_000L, RetryUtils.calculateBackoffDelayMillis(-1))
    }
}
