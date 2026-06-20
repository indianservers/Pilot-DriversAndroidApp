package com.indianservers.busdriver.domain.model

data class DriverMessage(
    val messageId: String,
    val title: String?,
    val message: String,
    val priority: String?,
    val sentAt: String?,
    val receivedAtMillis: Long,
    val adminControl: AdminControl?,
    val isRead: Boolean
)
