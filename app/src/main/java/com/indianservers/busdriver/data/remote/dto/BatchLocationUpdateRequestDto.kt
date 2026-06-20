package com.indianservers.busdriver.data.remote.dto

data class BatchLocationUpdateRequestDto(
    val school_code: String,
    val bus_id: String,
    val route_id: String?,
    val driver_id: String,
    val trip_id: String,
    val updates: List<BatchLocationItemDto>
)
