package com.indianservers.busdriver.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "driver_messages",
    indices = [
        Index(value = ["messageId"], unique = true),
        Index(value = ["receivedAtMillis"]),
        Index(value = ["isRead"])
    ]
)
data class DriverMessageEntity(
    @PrimaryKey val messageId: String,
    val title: String?,
    val message: String,
    val priority: String?,
    val sentAt: String?,
    val receivedAtMillis: Long,
    val adminControlType: String?,
    val adminControlReason: String?,
    val trackingConfigJson: String?,
    val isRead: Boolean
)
