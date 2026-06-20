package com.indianservers.busdriver.data.repository

import com.indianservers.busdriver.app.AppConstants
import com.indianservers.busdriver.data.preferences.SettingsPreferences
import com.indianservers.busdriver.utils.ValidationUtils
import kotlinx.coroutines.flow.Flow

class SettingsRepository(
    private val settingsPreferences: SettingsPreferences
) {
    val baseUrlFlow: Flow<String> = settingsPreferences.baseUrlFlow

    suspend fun updateBaseUrl(url: String): Result<String> {
        return ValidationUtils.validateBaseUrl(url).onSuccess { normalizedUrl ->
            settingsPreferences.saveBaseUrl(normalizedUrl)
        }
    }

    suspend fun resetBaseUrl(): Result<String> {
        settingsPreferences.resetBaseUrl()
        return Result.success(AppConstants.DEFAULT_BASE_URL)
    }
}
