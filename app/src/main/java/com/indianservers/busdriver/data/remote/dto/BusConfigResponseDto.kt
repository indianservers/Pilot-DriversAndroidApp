package com.indianservers.busdriver.data.remote.dto

data class BusConfigResponseDto(
    val success: Boolean,
    val message: String?,
    val bus_config: BusConfigDto?
)
