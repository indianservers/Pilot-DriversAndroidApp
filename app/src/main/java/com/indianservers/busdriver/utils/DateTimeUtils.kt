package com.indianservers.busdriver.utils

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object DateTimeUtils {
    fun currentTimestampMillis(): Long = System.currentTimeMillis()

    fun currentIsoTimestamp(): String = Instant.now().toString()

    fun toIsoTimestamp(epochMillis: Long): String = Instant.ofEpochMilli(epochMillis).toString()

    fun formatForTripId(epochMillis: Long): String {
        return DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochMilli(epochMillis))
    }
}
