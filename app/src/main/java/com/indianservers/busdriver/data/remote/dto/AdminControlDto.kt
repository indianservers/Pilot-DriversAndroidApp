package com.indianservers.busdriver.data.remote.dto

data class AdminControlDto(
    val type: String?,
    val reason: String?,
    val tracking_config: TrackingConfigDto?
)
