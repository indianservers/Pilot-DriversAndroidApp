package com.indianservers.busdriver.domain.model

data class SafetySyncSummary(
    val pendingCount: Int,
    val failedCount: Int,
    val sentCount: Int,
    val lastEventType: SafetyEventType?,
    val lastEventStatus: SafetyEventStatus?,
    val lastEventMessage: String?,
    val lastEventAtMillis: Long?
)
