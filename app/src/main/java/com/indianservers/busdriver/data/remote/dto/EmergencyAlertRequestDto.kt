package com.indianservers.busdriver.data.remote.dto

data class EmergencyAlertRequestDto(
    val school_code: String,
    val bus_id: String,
    val route_id: String?,
    val driver_id: String,
    val trip_id: String?,
    val latitude: Double?,
    val longitude: Double?,
    val accuracy: Float?,
    val emergency_type: String,
    val priority: String,
    val message: String?,
    val created_at: String,
    val source: String = "driver_android_app"
)
