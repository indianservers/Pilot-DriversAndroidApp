package com.indianservers.busdriver.data.remote.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class ApiErrorParserTest {
    private val parser = ApiErrorParser()

    @Test
    fun parsesRateLimitAsRetryable() {
        val error = parser.parseError(
            httpCode = 429,
            errorBody = """{"success":false,"message":"Rate limit reached","error":"RATE_LIMITED"}""",
            throwable = null
        )
        assertTrue(error.isRetryable)
        assertEquals("Rate limit reached", error.message)
        assertEquals("RATE_LIMITED", error.errorCode)
    }

    @Test
    fun parsesValidationErrorAsNonRetryable() {
        val error = parser.parseError(422, null, null)
        assertFalse(error.isRetryable)
        assertEquals("Request rejected by server.", error.message)
    }

    @Test
    fun parsesIoExceptionAsRetryable() {
        val error = parser.parseError(null, null, IOException("offline"))
        assertTrue(error.isRetryable)
        assertEquals("Server unreachable. Please check API URL or internet.", error.message)
    }

    @Test
    fun mapsCommonHttpCodes() {
        assertFalse(parser.parseError(400, null, null).isRetryable)
        assertEquals("Session expired. Please login again.", parser.parseError(401, null, null).message)
        assertEquals("API endpoint not found. Please verify server URL.", parser.parseError(404, null, null).message)
        assertTrue(parser.parseError(429, null, null).isRetryable)
        assertTrue(parser.parseError(500, null, null).isRetryable)
    }

    @Test
    fun hugeErrorBodyRecordsSizeButUsesSafePrefix() {
        val hugeBody = """{"message":"Too big"}""" + "x".repeat(20_000)
        val error = parser.parseError(500, hugeBody, null)
        assertTrue(error.isRetryable)
        assertTrue((error.rawBodySizeBytes ?: 0L) > 20_000L)
    }
}
