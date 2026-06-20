package com.indianservers.busdriver.utils

object RetryUtils {
    const val LOCATION_SYNC_BATCH_SIZE = 50
    const val LOCATION_SYNC_MAX_RETRY_COUNT = 5
    const val SYNCED_LOCATION_RETENTION_DAYS = 7L
    const val FAILED_LOCATION_RETENTION_DAYS = 30L
    const val SYNC_LOG_RETENTION_DAYS = 30L
    const val SAFETY_EVENT_MAX_RETRY_COUNT = 5
    const val SAFETY_EVENT_SYNC_LIMIT = 10
    const val SENT_SAFETY_EVENT_RETENTION_DAYS = 30L
    const val DRIVER_MESSAGE_RETENTION_DAYS = 30L

    fun calculateBackoffDelayMillis(retryCount: Int): Long {
        return when (retryCount.coerceAtLeast(0)) {
            0 -> 30_000L
            1 -> 60_000L
            2 -> 5 * 60_000L
            3 -> 15 * 60_000L
            else -> 30 * 60_000L
        }
    }
}
