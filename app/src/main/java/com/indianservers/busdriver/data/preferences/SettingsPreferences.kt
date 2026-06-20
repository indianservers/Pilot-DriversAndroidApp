package com.indianservers.busdriver.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.indianservers.busdriver.app.AppConstants
import com.indianservers.busdriver.domain.model.RouteProfile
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

    val routeProfileFlow: Flow<RouteProfile> = dataStore.data.map { preferences ->
        RouteProfile(
            routeId = preferences[ROUTE_ID_KEY],
            routeName = preferences[ROUTE_NAME_KEY],
            stops = preferences[ROUTE_STOPS_KEY],
            approximateTime = preferences[ROUTE_APPROX_TIME_KEY]
        )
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

    suspend fun saveRouteProfile(profile: RouteProfile) {
        dataStore.edit { preferences ->
            setOrRemove(preferences, ROUTE_ID_KEY, profile.routeId)
            setOrRemove(preferences, ROUTE_NAME_KEY, profile.routeName)
            setOrRemove(preferences, ROUTE_STOPS_KEY, profile.stops)
            setOrRemove(preferences, ROUTE_APPROX_TIME_KEY, profile.approximateTime)
        }
    }

    suspend fun clearRouteProfile() {
        dataStore.edit { preferences ->
            preferences.remove(ROUTE_ID_KEY)
            preferences.remove(ROUTE_NAME_KEY)
            preferences.remove(ROUTE_STOPS_KEY)
            preferences.remove(ROUTE_APPROX_TIME_KEY)
        }
    }

    private fun setOrRemove(
        preferences: androidx.datastore.preferences.core.MutablePreferences,
        key: Preferences.Key<String>,
        value: String?
    ) {
        val cleaned = value?.trim()
        if (cleaned.isNullOrBlank()) {
            preferences.remove(key)
        } else {
            preferences[key] = cleaned
        }
    }

    private companion object {
        val BASE_URL_KEY = stringPreferencesKey("base_url")
        val ROUTE_ID_KEY = stringPreferencesKey("route_id")
        val ROUTE_NAME_KEY = stringPreferencesKey("route_name")
        val ROUTE_STOPS_KEY = stringPreferencesKey("route_stops")
        val ROUTE_APPROX_TIME_KEY = stringPreferencesKey("route_approx_time")
    }
}
