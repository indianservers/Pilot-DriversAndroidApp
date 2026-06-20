package com.indianservers.busdriver.data.repository

import com.indianservers.busdriver.app.AppConstants
import com.indianservers.busdriver.data.preferences.SettingsPreferences
import com.indianservers.busdriver.domain.model.RouteProfile
import com.indianservers.busdriver.utils.ValidationUtils
import kotlinx.coroutines.flow.Flow

class SettingsRepository(
    private val settingsPreferences: SettingsPreferences
) {
    val baseUrlFlow: Flow<String> = settingsPreferences.baseUrlFlow
    val routeProfileFlow: Flow<RouteProfile> = settingsPreferences.routeProfileFlow

    suspend fun updateBaseUrl(url: String): Result<String> {
        return ValidationUtils.validateBaseUrl(url).onSuccess { normalizedUrl ->
            settingsPreferences.saveBaseUrl(normalizedUrl)
        }
    }

    suspend fun resetBaseUrl(): Result<String> {
        settingsPreferences.resetBaseUrl()
        return Result.success(AppConstants.DEFAULT_BASE_URL)
    }

    suspend fun saveRouteProfile(
        routeId: String,
        routeName: String,
        stops: String,
        approximateTime: String
    ): Result<RouteProfile> {
        val profile = RouteProfile(
            routeId = routeId.trim().ifBlank { null },
            routeName = routeName.trim().ifBlank { null },
            stops = stops.trim().ifBlank { null },
            approximateTime = approximateTime.trim().ifBlank { null }
        )
        if (profile.routeId.isNullOrBlank() && profile.routeName.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("Enter route name or route ID."))
        }
        settingsPreferences.saveRouteProfile(profile)
        return Result.success(profile)
    }

    suspend fun clearRouteProfile(): Result<RouteProfile> {
        settingsPreferences.clearRouteProfile()
        return Result.success(RouteProfile())
    }
}
