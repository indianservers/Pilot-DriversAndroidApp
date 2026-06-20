package com.indianservers.busdriver.diagnostics

import android.content.Context
import com.indianservers.busdriver.BuildConfig
import com.indianservers.busdriver.data.local.dao.SafetyEventDao
import com.indianservers.busdriver.data.preferences.DiagnosticsPreferences
import com.indianservers.busdriver.data.preferences.SessionManager
import com.indianservers.busdriver.data.preferences.SettingsPreferences
import com.indianservers.busdriver.data.repository.BusConfigRepository
import com.indianservers.busdriver.data.repository.LocationQueueRepository
import com.indianservers.busdriver.data.repository.TripRepository
import com.indianservers.busdriver.utils.LocationUtils
import com.indianservers.busdriver.utils.PermissionUtils
import com.indianservers.busdriver.utils.ValidationUtils
import kotlinx.coroutines.flow.first

class ProductionReadinessChecker(
    private val context: Context,
    private val settingsPreferences: SettingsPreferences,
    private val sessionManager: SessionManager,
    private val busConfigRepository: BusConfigRepository,
    private val tripRepository: TripRepository,
    private val locationQueueRepository: LocationQueueRepository,
    private val safetyEventDao: SafetyEventDao,
    private val diagnosticsPreferences: DiagnosticsPreferences
) {
    suspend fun generateReadinessSummary(): String {
        val baseUrl = settingsPreferences.baseUrlFlow.first()
        val session = sessionManager.getCurrentSession()
        val activeBus = session.assignedBuses.firstOrNull()
        val busConfig = activeBus?.let { busConfigRepository.getCachedBusConfig(it.busId) }
        val activeTrip = activeBus?.let { tripRepository.getActiveTrip(it.busId) }
        val syncSummary = locationQueueRepository.observeSyncSummary().first()
        val pendingSafetyCount = safetyEventDao.observePendingCount().first()
        val diagnostics = diagnosticsPreferences.diagnosticsFlow.first()
        val gps = runCatching { LocationUtils.getGpsStatus(context) }.getOrNull()
        val validBaseUrl = ValidationUtils.validateBaseUrl(baseUrl).isSuccess

        return buildString {
            appendLine("Production Readiness Summary")
            appendLine("API URL valid: $validBaseUrl")
            appendLine("HTTPS: ${baseUrl.startsWith("https://")}")
            if (baseUrl.startsWith("http://")) appendLine("Warning: HTTP is not secure. Use HTTPS for production.")
            appendLine("Logged in: ${session.isLoggedIn}")
            appendLine("Location permission: ${PermissionUtils.hasRequiredLocationPermission(context)}")
            appendLine("GPS enabled: ${gps?.isLocationEnabled ?: "unknown"}")
            appendLine("Notification permission: ${PermissionUtils.hasNotificationPermission(context)}")
            appendLine("Bus config cached: ${busConfig != null}")
            appendLine("Active trip: ${activeTrip?.serverTripId != null}")
            appendLine("Pending location sync: ${syncSummary.pendingCount}")
            appendLine("Pending safety sync: $pendingSafetyCount")
            appendLine("Last health: ${diagnostics.healthStatus}")
            appendLine("Build type: ${BuildConfig.BUILD_TYPE}")
            appendLine("Environment: ${BuildConfig.APP_ENVIRONMENT}")
            appendLine("Mock location allowed: ${BuildConfig.ALLOW_MOCK_LOCATION}")
            appendLine("Verbose logging enabled: ${BuildConfig.ENABLE_VERBOSE_LOGGING}")
        }
    }
}
