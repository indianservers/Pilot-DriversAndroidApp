package com.indianservers.busdriver.logging

import android.util.Log
import com.indianservers.busdriver.BuildConfig

object AppLogger {
    private const val MAX_RELEASE_MESSAGE_LENGTH = 160
    private val secretPatterns = listOf(
        Regex("(?i)(access[_-]?token|refresh[_-]?token|password)\\s*[:=]\\s*[^\\s,]+"),
        Regex("(?i)authorization\\s*[:=]\\s*bearer\\s+[^\\s,]+"),
        Regex("(?i)bearer\\s+[A-Za-z0-9._~-]+")
    )
    private val preciseCoordinatePattern = Regex("[-+]?\\d{1,2}\\.\\d{4,}")

    fun d(tag: String, message: String, throwable: Throwable? = null) {
        if (BuildConfig.ENABLE_VERBOSE_LOGGING) {
            Log.d(tag, sanitize(message, allowCoordinates = false), throwable)
        }
    }

    fun i(tag: String, message: String, throwable: Throwable? = null) {
        if (BuildConfig.ENABLE_VERBOSE_LOGGING) {
            Log.i(tag, sanitize(message, allowCoordinates = false), throwable)
        }
    }

    fun w(tag: String, message: String, throwable: Throwable? = null) {
        Log.w(tag, releaseSafeMessage(message), throwable)
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        Log.e(tag, releaseSafeMessage(message), throwable)
    }

    fun sanitize(message: String, allowCoordinates: Boolean = BuildConfig.DEBUG): String {
        var sanitized = message
        secretPatterns.forEach { pattern ->
            sanitized = sanitized.replace(pattern) { match ->
                match.value.substringBefore(":").substringBefore("=") + "=<redacted>"
            }
        }
        if (!allowCoordinates) {
            sanitized = sanitized.replace(preciseCoordinatePattern, "<coordinate>")
        }
        return sanitized
    }

    private fun releaseSafeMessage(message: String): String {
        val sanitized = sanitize(message, allowCoordinates = false)
        return if (BuildConfig.ENABLE_VERBOSE_LOGGING || sanitized.length <= MAX_RELEASE_MESSAGE_LENGTH) {
            sanitized
        } else {
            sanitized.take(MAX_RELEASE_MESSAGE_LENGTH) + "..."
        }
    }
}
