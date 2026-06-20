package com.indianservers.busdriver.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.indianservers.busdriver.domain.model.ApiDiagnostics
import com.indianservers.busdriver.domain.model.ApiErrorInfo
import com.indianservers.busdriver.domain.model.ApiHealthStatus
import com.indianservers.busdriver.domain.model.RateLimitInfo
import com.indianservers.busdriver.domain.model.ServerScalabilityProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

private val Context.diagnosticsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bus_driver_diagnostics"
)

class DiagnosticsPreferences(
    context: Context,
    settingsPreferences: SettingsPreferences
) {
    private val dataStore = context.applicationContext.diagnosticsDataStore

    val diagnosticsFlow: Flow<ApiDiagnostics> = combine(
        settingsPreferences.baseUrlFlow,
        dataStore.data
    ) { baseUrl, preferences ->
        ApiDiagnostics(
            baseUrl = baseUrl,
            healthStatus = preferences[HEALTH_STATUS_KEY]?.let {
                runCatching { ApiHealthStatus.valueOf(it) }.getOrNull()
            } ?: ApiHealthStatus.UNKNOWN,
            lastCheckedAtMillis = preferences[LAST_CHECKED_AT_KEY],
            serverTime = preferences[SERVER_TIME_KEY],
            apiVersion = preferences[API_VERSION_KEY],
            environment = preferences[ENVIRONMENT_KEY],
            message = preferences[MESSAGE_KEY],
            latencyMs = preferences[LATENCY_MS_KEY],
            lastHttpCode = preferences[HTTP_CODE_KEY],
            rateLimitInfo = RateLimitInfo(
                limitPerMinute = preferences[RATE_LIMIT_PER_MINUTE_KEY],
                remaining = preferences[RATE_LIMIT_REMAINING_KEY],
                resetAfterSeconds = preferences[RATE_LIMIT_RESET_SECONDS_KEY]
            ),
            serverScalabilityProfile = ServerScalabilityProfile(
                recommendedLocationIntervalSeconds = preferences[RECOMMENDED_INTERVAL_KEY],
                minimumDistanceMeters = preferences[MINIMUM_DISTANCE_KEY],
                batchSize = preferences[BATCH_SIZE_KEY],
                maxRetryCount = preferences[MAX_RETRY_KEY],
                parentDeliveryMode = preferences[PARENT_DELIVERY_MODE_KEY],
                latestLocationCacheEnabled = preferences[LATEST_CACHE_ENABLED_KEY]
            ),
            lastError = preferences[ERROR_MESSAGE_KEY]?.let { message ->
                ApiErrorInfo(
                    httpCode = preferences[HTTP_CODE_KEY],
                    errorCode = preferences[ERROR_CODE_KEY],
                    message = message,
                    isRetryable = preferences[ERROR_RETRYABLE_KEY] ?: false,
                    rawBodySizeBytes = preferences[ERROR_BODY_SIZE_KEY]
                )
            }
        )
    }

    suspend fun saveDiagnostics(diagnostics: ApiDiagnostics) {
        dataStore.edit { preferences ->
            preferences[HEALTH_STATUS_KEY] = diagnostics.healthStatus.name
            diagnostics.lastCheckedAtMillis?.let { preferences[LAST_CHECKED_AT_KEY] = it }
            setOrRemove(preferences, SERVER_TIME_KEY, diagnostics.serverTime)
            setOrRemove(preferences, API_VERSION_KEY, diagnostics.apiVersion)
            setOrRemove(preferences, ENVIRONMENT_KEY, diagnostics.environment)
            setOrRemove(preferences, MESSAGE_KEY, diagnostics.message)
            diagnostics.latencyMs?.let { preferences[LATENCY_MS_KEY] = it } ?: preferences.remove(LATENCY_MS_KEY)
            diagnostics.lastHttpCode?.let { preferences[HTTP_CODE_KEY] = it } ?: preferences.remove(HTTP_CODE_KEY)
            diagnostics.rateLimitInfo?.let {
                it.limitPerMinute?.let { value -> preferences[RATE_LIMIT_PER_MINUTE_KEY] = value }
                    ?: preferences.remove(RATE_LIMIT_PER_MINUTE_KEY)
                it.remaining?.let { value -> preferences[RATE_LIMIT_REMAINING_KEY] = value }
                    ?: preferences.remove(RATE_LIMIT_REMAINING_KEY)
                it.resetAfterSeconds?.let { value -> preferences[RATE_LIMIT_RESET_SECONDS_KEY] = value }
                    ?: preferences.remove(RATE_LIMIT_RESET_SECONDS_KEY)
            }
            diagnostics.serverScalabilityProfile?.let {
                it.recommendedLocationIntervalSeconds?.let { value -> preferences[RECOMMENDED_INTERVAL_KEY] = value }
                    ?: preferences.remove(RECOMMENDED_INTERVAL_KEY)
                it.minimumDistanceMeters?.let { value -> preferences[MINIMUM_DISTANCE_KEY] = value }
                    ?: preferences.remove(MINIMUM_DISTANCE_KEY)
                it.batchSize?.let { value -> preferences[BATCH_SIZE_KEY] = value }
                    ?: preferences.remove(BATCH_SIZE_KEY)
                it.maxRetryCount?.let { value -> preferences[MAX_RETRY_KEY] = value }
                    ?: preferences.remove(MAX_RETRY_KEY)
                setOrRemove(preferences, PARENT_DELIVERY_MODE_KEY, it.parentDeliveryMode)
                it.latestLocationCacheEnabled?.let { value -> preferences[LATEST_CACHE_ENABLED_KEY] = value }
                    ?: preferences.remove(LATEST_CACHE_ENABLED_KEY)
            }
            diagnostics.lastError?.let {
                preferences[ERROR_MESSAGE_KEY] = it.message
                setOrRemove(preferences, ERROR_CODE_KEY, it.errorCode)
                preferences[ERROR_RETRYABLE_KEY] = it.isRetryable
                it.rawBodySizeBytes?.let { value -> preferences[ERROR_BODY_SIZE_KEY] = value }
                    ?: preferences.remove(ERROR_BODY_SIZE_KEY)
            } ?: run {
                preferences.remove(ERROR_MESSAGE_KEY)
                preferences.remove(ERROR_CODE_KEY)
                preferences.remove(ERROR_RETRYABLE_KEY)
                preferences.remove(ERROR_BODY_SIZE_KEY)
            }
        }
    }

    suspend fun clearDiagnostics() {
        dataStore.edit { it.clear() }
    }

    private fun setOrRemove(preferences: MutablePreferences, key: Preferences.Key<String>, value: String?) {
        if (value == null) preferences.remove(key) else preferences[key] = value
    }

    private companion object {
        val HEALTH_STATUS_KEY = stringPreferencesKey("last_health_status")
        val LAST_CHECKED_AT_KEY = longPreferencesKey("last_health_checked_at")
        val SERVER_TIME_KEY = stringPreferencesKey("last_server_time")
        val API_VERSION_KEY = stringPreferencesKey("last_api_version")
        val ENVIRONMENT_KEY = stringPreferencesKey("last_environment")
        val MESSAGE_KEY = stringPreferencesKey("last_health_message")
        val LATENCY_MS_KEY = longPreferencesKey("last_latency_ms")
        val HTTP_CODE_KEY = intPreferencesKey("last_http_code")
        val RATE_LIMIT_PER_MINUTE_KEY = intPreferencesKey("last_rate_limit_per_minute")
        val RATE_LIMIT_REMAINING_KEY = intPreferencesKey("last_rate_limit_remaining")
        val RATE_LIMIT_RESET_SECONDS_KEY = intPreferencesKey("last_rate_limit_reset_seconds")
        val RECOMMENDED_INTERVAL_KEY = intPreferencesKey("recommended_location_interval_seconds")
        val MINIMUM_DISTANCE_KEY = intPreferencesKey("minimum_distance_meters")
        val BATCH_SIZE_KEY = intPreferencesKey("batch_size")
        val MAX_RETRY_KEY = intPreferencesKey("max_retry_count")
        val PARENT_DELIVERY_MODE_KEY = stringPreferencesKey("parent_delivery_mode")
        val LATEST_CACHE_ENABLED_KEY = booleanPreferencesKey("latest_location_cache_enabled")
        val ERROR_MESSAGE_KEY = stringPreferencesKey("last_error_message")
        val ERROR_CODE_KEY = stringPreferencesKey("last_error_code")
        val ERROR_RETRYABLE_KEY = booleanPreferencesKey("last_error_retryable")
        val ERROR_BODY_SIZE_KEY = longPreferencesKey("last_error_body_size")
    }
}
