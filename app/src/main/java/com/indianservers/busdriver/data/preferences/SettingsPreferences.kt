package com.indianservers.busdriver.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.indianservers.busdriver.app.AppConstants
import com.indianservers.busdriver.utils.ValidationUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = AppConstants.SETTINGS_PREF_NAME
)

class SettingsPreferences(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore

    val baseUrlFlow: Flow<String> = dataStore.data.map { preferences ->
        preferences[BASE_URL_KEY] ?: AppConstants.DEFAULT_BASE_URL
    }

    suspend fun saveBaseUrl(url: String) {
        val normalizedUrl = ValidationUtils.normalizeBaseUrl(url)
        dataStore.edit { preferences ->
            preferences[BASE_URL_KEY] = normalizedUrl
        }
    }

    suspend fun resetBaseUrl() {
        dataStore.edit { preferences ->
            preferences[BASE_URL_KEY] = AppConstants.DEFAULT_BASE_URL
        }
    }

    private companion object {
        val BASE_URL_KEY = stringPreferencesKey("base_url")
    }
}
