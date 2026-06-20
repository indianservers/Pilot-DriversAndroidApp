package com.indianservers.busdriver.domain.model

data class BroadcastAck(
    val success: Boolean,
    val message: String?,
    val acceptedSequenceNo: Long?,
    val serverTime: String?,
    val receivedAtMillis: Long
)
