package com.indianservers.busdriver.data.remote.dto

data class ServerConfigDto(
    val recommended_location_interval_seconds: Int?,
    val minimum_distance_meters: Int?,
    val batch_size: Int?,
    val max_retry_count: Int?,
    val parent_delivery_mode: String?,
    val latest_location_cache_enabled: Boolean?
)
