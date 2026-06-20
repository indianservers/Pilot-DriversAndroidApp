package com.indianservers.busdriver.utils

import com.indianservers.busdriver.domain.model.LocationBroadcastPayload

object PayloadSizeUtils {
    fun estimateUtf8Bytes(text: String): Long = text.toByteArray(Charsets.UTF_8).size.toLong()

    fun estimateLocationPayloadBytes(payload: LocationBroadcastPayload): Long {
        val text = buildString {
            append(payload.schoolCode)
            append(payload.busId)
            append(payload.routeId.orEmpty())
            append(payload.driverId)
            append(payload.tripId)
            append(payload.location.latitude)
            append(payload.location.longitude)
            append(payload.location.accuracyMeters)
            append(payload.location.speedMetersPerSecond)
            append(payload.location.bearingDegrees)
            append(payload.location.altitudeMeters)
            append(payload.location.recordedAtMillis)
            append(payload.sequenceNo)
            append(payload.batteryPercent)
            append(payload.networkType)
            append(payload.movementStatus)
        }
        return estimateUtf8Bytes(text) + 240L
    }

    fun estimateBatchPayloadBytes(itemsCount: Int, averageItemBytes: Long): Long {
        return 180L + (itemsCount.coerceAtLeast(0) * averageItemBytes)
    }
}
