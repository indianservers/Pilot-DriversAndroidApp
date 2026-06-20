package com.indianservers.busdriver.domain.model

data class ServerScalabilityProfile(
    val recommendedLocationIntervalSeconds: Int?,
    val minimumDistanceMeters: Int?,
    val batchSize: Int?,
    val maxRetryCount: Int?,
    val parentDeliveryMode: String?,
    val latestLocationCacheEnabled: Boolean?
)
