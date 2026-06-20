package com.indianservers.busdriver.domain.model

data class SafetyEvent(
    val localId: String,
    val serverEventId: String?,
    val schoolCode: String,
    val busId: String,
    val routeId: String?,
    val driverId: String,
    val tripId: String?,
    val eventType: SafetyEventType,
    val priority: SafetyEventPriority,
    val message: String?,
    val latitude: Double?,
    val longitude: Double?,
    val accuracy: Float?,
    val recordedAt: String,
    val recordedAtMillis: Long,
    val status: SafetyEventStatus,
    val retryCount: Int,
    val lastErrorMessage: String?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)
