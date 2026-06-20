package com.indianservers.busdriver.data.remote.dto

data class DriverMessageDto(
    val message_id: String,
    val title: String?,
    val message: String,
    val priority: String?,
    val sent_at: String?,
    val admin_control: AdminControlDto?
)
