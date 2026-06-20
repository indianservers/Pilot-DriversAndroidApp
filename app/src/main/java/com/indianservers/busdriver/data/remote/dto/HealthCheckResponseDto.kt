package com.indianservers.busdriver.data.remote.dto

data class HealthCheckResponseDto(
    val success: Boolean,
    val message: String?,
    val server_time: String?,
    val api_version: String?,
    val environment: String?,
    val status: String?,
    val config: ServerConfigDto?,
    val rate_limit: RateLimitDto?
)
