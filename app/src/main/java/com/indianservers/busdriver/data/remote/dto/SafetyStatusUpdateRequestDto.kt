package com.indianservers.busdriver.data.remote.dto

data class SafetyStatusUpdateRequestDto(
    val school_code: String,
    val bus_id: String,
    val route_id: String?,
    val driver_id: String,
    val trip_id: String?,
    val status_type: String,
    val priority: String,
    val message: String?,
    val latitude: Double?,
    val longitude: Double?,
    val accuracy: Float?,
    val sent_at: String,
    val source: String = "driver_android_app"
)
