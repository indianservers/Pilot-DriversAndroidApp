package com.indianservers.busdriver.domain.model

data class BatchSyncResult(
    val success: Boolean,
    val acceptedSequenceNumbers: List<Long>,
    val rejectedSequenceNumbers: List<Long>,
    val message: String?,
    val syncedCount: Int,
    val failedCount: Int
)
