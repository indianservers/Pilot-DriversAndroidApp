package com.indianservers.busdriver.data.remote.dto

data class RateLimitDto(
    val limit_per_minute: Int?,
    val remaining: Int?,
    val reset_after_seconds: Int?
)
