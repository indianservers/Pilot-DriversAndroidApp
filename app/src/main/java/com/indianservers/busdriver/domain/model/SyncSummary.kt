package com.indianservers.busdriver.domain.model

data class SyncSummary(
    val pendingCount: Int,
    val syncingCount: Int,
    val syncedCount: Int,
    val failedCount: Int,
    val rejectedCount: Int,
    val lastSyncAtMillis: Long?,
    val lastSyncMessage: String?
)
