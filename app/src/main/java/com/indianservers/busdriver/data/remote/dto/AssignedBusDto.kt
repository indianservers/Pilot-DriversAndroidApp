package com.indianservers.busdriver.data.remote.dto

data class AssignedBusDto(
    val bus_id: String,
    val bus_number: String,
    val route_id: String?,
    val route_name: String?
)
