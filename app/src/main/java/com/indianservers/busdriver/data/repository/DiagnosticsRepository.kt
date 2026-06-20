package com.indianservers.busdriver.data.repository

import android.content.Context
import com.indianservers.busdriver.data.preferences.DiagnosticsPreferences
import com.indianservers.busdriver.data.preferences.SettingsPreferences
import com.indianservers.busdriver.data.remote.api.HealthApiService
import com.indianservers.busdriver.data.remote.dto.HealthCheckResponseDto
import com.indianservers.busdriver.data.remote.dto.RateLimitDto
import com.indianservers.busdriver.data.remote.dto.ServerConfigDto
import com.indianservers.busdriver.data.remote.network.ApiErrorParser
import com.indianservers.busdriver.data.remote.network.ApiResult
import com.indianservers.busdriver.data.remote.network.DynamicRetrofitFactory
import com.indianservers.busdriver.domain.model.ApiDiagnostics
import com.indianservers.busdriver.domain.model.ApiErrorInfo
import com.indianservers.busdriver.domain.model.ApiHealthStatus
import com.indianservers.busdriver.domain.model.NetworkDiagnosticResult
import com.indianservers.busdriver.domain.model.RateLimitInfo
import com.indianservers.busdriver.domain.model.ServerScalabilityProfile
import com.indianservers.busdriver.utils.NetworkUtils
import com.indianservers.busdriver.utils.ValidationUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class DiagnosticsRepository(
    private val context: Context,
    private val dynamicRetrofitFactory: DynamicRetrofitFactory,
    private val settingsPreferences: SettingsPreferences,
    private val diagnosticsPreferences: DiagnosticsPreferences,
    private val apiErrorParser: ApiErrorParser
) {
    val diagnosticsFlow: Flow<ApiDiagnostics> = diagnosticsPreferences.diagnosticsFlow

    suspend fun runHealthCheck(): ApiResult<ApiDiagnostics> {
        val baseUrl = settingsPreferences.baseUrlFlow.first()
        ValidationUtils.validateBaseUrl(baseUrl).getOrElse {
            val diagnostics = errorDiagnostics(
                baseUrl = baseUrl,
                status = ApiHealthStatus.ERROR,
                message = it.message ?: "Invalid API URL.",
                latencyMs = null,
                httpCode = null,
                error = ApiErrorInfo(null, "INVALID_URL", it.message ?: "Invalid API URL.", false, null)
            )
            diagnosticsPreferences.saveDiagnostics(diagnostics)
            return ApiResult.Error(diagnostics.message ?: "Invalid API URL.")
        }

        val network = NetworkUtils.getNetworkStatus(context)
        if (!network.isConnected) {
            val diagnostics = errorDiagnostics(
                baseUrl = baseUrl,
                status = ApiHealthStatus.UNREACHABLE,
                message = "No internet connection.",
                latencyMs = null,
                httpCode = null,
                error = ApiErrorInfo(null, "NETWORK_OFFLINE", "No internet connection.", true, null)
            )
            diagnosticsPreferences.saveDiagnostics(diagnostics)
            return ApiResult.Error("No internet connection.")
        }

        val startedAt = System.currentTimeMillis()
        return try {
            val api = dynamicRetrofitFactory.createHealthRetrofit().create(HealthApiService::class.java)
            val response = api.healthCheck()
            val latency = System.currentTimeMillis() - startedAt
            val body = response.body()
            if (response.isSuccessful && body != null && body.success) {
                val diagnostics = body.toDiagnostics(baseUrl, latency, response.code())
                diagnosticsPreferences.saveDiagnostics(diagnostics)
                ApiResult.Success(diagnostics)
            } else {
                val errorBody = response.errorBody()?.string()
                val error = apiErrorParser.parseError(response.code(), errorBody, null)
                val status = when (response.code()) {
                    401 -> ApiHealthStatus.UNAUTHORIZED
                    429 -> ApiHealthStatus.RATE_LIMITED
                    in 500..599 -> ApiHealthStatus.DEGRADED
                    else -> ApiHealthStatus.ERROR
                }
                val diagnostics = errorDiagnostics(baseUrl, status, error.message, latency, response.code(), error)
                diagnosticsPreferences.saveDiagnostics(diagnostics)
                ApiResult.Error(error.message, code = response.code())
            }
        } catch (exception: Exception) {
            val latency = System.currentTimeMillis() - startedAt
            val error = apiErrorParser.parseError(null, null, exception)
            val diagnostics = errorDiagnostics(baseUrl, ApiHealthStatus.UNREACHABLE, error.message, latency, null, error)
            diagnosticsPreferences.saveDiagnostics(diagnostics)
            ApiResult.Error(error.message, throwable = exception)
        }
    }

    suspend fun testServerConnection(): ApiResult<NetworkDiagnosticResult> {
        val startedAt = System.currentTimeMillis()
        return when (val result = runHealthCheck()) {
            is ApiResult.Success -> ApiResult.Success(
                NetworkDiagnosticResult(
                    isConnected = true,
                    networkType = NetworkUtils.getNetworkStatus(context).type,
                    canReachServer = true,
                    latencyMs = result.data.latencyMs ?: (System.currentTimeMillis() - startedAt),
                    message = result.data.message ?: "Server connection successful."
                )
            )
            is ApiResult.Error -> ApiResult.Error(result.message, result.code, result.throwable)
            ApiResult.Loading -> ApiResult.Loading
        }
    }

    suspend fun clearDiagnostics() {
        diagnosticsPreferences.clearDiagnostics()
    }

    private fun HealthCheckResponseDto.toDiagnostics(
        baseUrl: String,
        latency: Long,
        httpCode: Int
    ): ApiDiagnostics {
        val normalizedStatus = when (status?.lowercase()) {
            "healthy", "ok" -> ApiHealthStatus.HEALTHY
            "degraded" -> ApiHealthStatus.DEGRADED
            else -> ApiHealthStatus.HEALTHY
        }
        return ApiDiagnostics(
            baseUrl = baseUrl,
            healthStatus = normalizedStatus,
            lastCheckedAtMillis = System.currentTimeMillis(),
            serverTime = server_time,
            apiVersion = api_version,
            environment = environment,
            message = message ?: "API is healthy.",
            latencyMs = latency,
            lastHttpCode = httpCode,
            rateLimitInfo = rate_limit.toDomain(),
            serverScalabilityProfile = config.toDomain(),
            lastError = null
        )
    }

    private fun errorDiagnostics(
        baseUrl: String,
        status: ApiHealthStatus,
        message: String,
        latencyMs: Long?,
        httpCode: Int?,
        error: ApiErrorInfo
    ): ApiDiagnostics {
        return ApiDiagnostics(
            baseUrl = baseUrl,
            healthStatus = status,
            lastCheckedAtMillis = System.currentTimeMillis(),
            serverTime = null,
            apiVersion = null,
            environment = null,
            message = message,
            latencyMs = latencyMs,
            lastHttpCode = httpCode,
            rateLimitInfo = null,
            serverScalabilityProfile = null,
            lastError = error
        )
    }
}

private fun RateLimitDto?.toDomain(): RateLimitInfo? {
    return this?.let {
        RateLimitInfo(
            limitPerMinute = limit_per_minute,
            remaining = remaining,
            resetAfterSeconds = reset_after_seconds
        )
    }
}

private fun ServerConfigDto?.toDomain(): ServerScalabilityProfile? {
    return this?.let {
        ServerScalabilityProfile(
            recommendedLocationIntervalSeconds = recommended_location_interval_seconds,
            minimumDistanceMeters = minimum_distance_meters,
            batchSize = batch_size,
            maxRetryCount = max_retry_count,
            parentDeliveryMode = parent_delivery_mode,
            latestLocationCacheEnabled = latest_location_cache_enabled
        )
    }
}
