package com.indianservers.busdriver.domain.model

data class SequenceState(
    val busId: String,
    val tripId: String?,
    val currentSequenceNo: Long,
    val updatedAtMillis: Long
)
