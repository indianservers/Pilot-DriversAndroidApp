package com.indianservers.busdriver.domain.model

data class RateLimitInfo(
    val limitPerMinute: Int?,
    val remaining: Int?,
    val resetAfterSeconds: Int?
)
