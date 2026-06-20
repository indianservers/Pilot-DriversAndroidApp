package com.indianservers.busdriver.data.remote.dto

data class BatchLocationItemDto(
    val sequence_no: Long,
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float?,
    val speed: Float?,
    val bearing: Float?,
    val altitude: Double?,
    val recorded_at: String,
    val battery_percent: Int?,
    val network_type: String?,
    val status: String,
    val source: String = "driver_android_app"
)
