package com.indianservers.busdriver.domain.model

data class BroadcastState(
    val status: BroadcastStatus = BroadcastStatus.IDLE,
    val isBroadcastingEnabled: Boolean = false,
    val temporaryTripId: String? = null,
    val activeServerTripId: String? = null,
    val previousBroadcastingEnabledBeforePause: Boolean = false,
    val lastSentLocation: BusLocation? = null,
    val lastSentAtMillis: Long? = null,
    val lastAttemptAtMillis: Long? = null,
    val lastAck: BroadcastAck? = null,
    val lastFailureMessage: String? = null,
    val lastDecisionReason: String? = null,
    val currentSequenceNo: Long = 0L,
    val totalSentCount: Long = 0L,
    val totalFailedCount: Long = 0L
)
