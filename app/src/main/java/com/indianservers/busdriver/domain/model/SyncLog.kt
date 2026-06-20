package com.indianservers.busdriver.domain.model

data class SyncLog(
    val id: Long,
    val syncType: String,
    val status: String,
    val message: String?,
    val startedAtMillis: Long,
    val endedAtMillis: Long?,
    val recordsAttempted: Int,
    val recordsSucceeded: Int,
    val recordsFailed: Int
)
