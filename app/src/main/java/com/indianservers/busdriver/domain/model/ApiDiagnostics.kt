package com.indianservers.busdriver.domain.model

data class ApiDiagnostics(
    val baseUrl: String,
    val healthStatus: ApiHealthStatus,
    val lastCheckedAtMillis: Long?,
    val serverTime: String?,
    val apiVersion: String?,
    val environment: String?,
    val message: String?,
    val latencyMs: Long?,
    val lastHttpCode: Int?,
    val rateLimitInfo: RateLimitInfo?,
    val serverScalabilityProfile: ServerScalabilityProfile?,
    val lastError: ApiErrorInfo?
)
