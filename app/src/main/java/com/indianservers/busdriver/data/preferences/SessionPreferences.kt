package com.indianservers.busdriver.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.indianservers.busdriver.domain.model.AssignedBus
import com.indianservers.busdriver.domain.model.Driver
import com.indianservers.busdriver.domain.model.DriverSession
import com.indianservers.busdriver.security.SecureStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bus_driver_session"
)

class SessionPreferences(
    context: Context,
    private val secureStorage: SecureStorage
) {
    private val dataStore = context.applicationContext.sessionDataStore

    val sessionFlow: Flow<DriverSession> = dataStore.data.map { preferences ->
        val accessToken = secureStorage.getAccessToken()
        val refreshToken = secureStorage.getRefreshToken()
        val isLoggedIn = preferences[IS_LOGGED_IN_KEY] == true && !accessToken.isNullOrBlank()

        DriverSession(
            isLoggedIn = isLoggedIn,
            accessToken = accessToken,
            refreshToken = refreshToken,
            schoolCode = preferences[SCHOOL_CODE_KEY],
            driver = preferences[DRIVER_ID_KEY]?.let { driverId ->
                Driver(
                    driverId = driverId,
                    name = preferences[DRIVER_NAME_KEY].orEmpty(),
                    mobile = preferences[DRIVER_MOBILE_KEY]
                )
            },
            assignedBuses = buildAssignedBusList(preferences)
        )
    }

    suspend fun saveSession(
        schoolCode: String,
        accessToken: String,
        refreshToken: String?,
        driver: Driver,
        assignedBuses: List<AssignedBus>
    ) {
        secureStorage.saveAccessToken(accessToken)
        if (!refreshToken.isNullOrBlank()) {
            secureStorage.saveRefreshToken(refreshToken)
        }

        val activeBus = assignedBuses.firstOrNull()
        dataStore.edit { preferences ->
            preferences[IS_LOGGED_IN_KEY] = true
            preferences[SCHOOL_CODE_KEY] = schoolCode
            preferences[DRIVER_ID_KEY] = driver.driverId
            preferences[DRIVER_NAME_KEY] = driver.name
            driver.mobile?.let { preferences[DRIVER_MOBILE_KEY] = it }
                ?: preferences.remove(DRIVER_MOBILE_KEY)

            if (activeBus != null) {
                preferences[ASSIGNED_BUS_ID_KEY] = activeBus.busId
                preferences[ASSIGNED_BUS_NUMBER_KEY] = activeBus.busNumber
                activeBus.routeId?.let { preferences[ASSIGNED_ROUTE_ID_KEY] = it }
                    ?: preferences.remove(ASSIGNED_ROUTE_ID_KEY)
                activeBus.routeName?.let { preferences[ASSIGNED_ROUTE_NAME_KEY] = it }
                    ?: preferences.remove(ASSIGNED_ROUTE_NAME_KEY)
            } else {
                preferences.remove(ASSIGNED_BUS_ID_KEY)
                preferences.remove(ASSIGNED_BUS_NUMBER_KEY)
                preferences.remove(ASSIGNED_ROUTE_ID_KEY)
                preferences.remove(ASSIGNED_ROUTE_NAME_KEY)
            }
        }
    }

    suspend fun clearSession() {
        secureStorage.clearTokens()
        dataStore.edit { preferences ->
            preferences.clear()
        }
    }

    suspend fun getCurrentSession(): DriverSession = sessionFlow.first()

    private fun buildAssignedBusList(preferences: Preferences): List<AssignedBus> {
        val busId = preferences[ASSIGNED_BUS_ID_KEY] ?: return emptyList()
        val busNumber = preferences[ASSIGNED_BUS_NUMBER_KEY] ?: return emptyList()
        return listOf(
            AssignedBus(
                busId = busId,
                busNumber = busNumber,
                routeId = preferences[ASSIGNED_ROUTE_ID_KEY],
                routeName = preferences[ASSIGNED_ROUTE_NAME_KEY]
            )
        )
    }

    private companion object {
        val IS_LOGGED_IN_KEY = booleanPreferencesKey("is_logged_in")
        val SCHOOL_CODE_KEY = stringPreferencesKey("school_code")
        val DRIVER_ID_KEY = stringPreferencesKey("driver_id")
        val DRIVER_NAME_KEY = stringPreferencesKey("driver_name")
        val DRIVER_MOBILE_KEY = stringPreferencesKey("driver_mobile")
        val ASSIGNED_BUS_ID_KEY = stringPreferencesKey("assigned_bus_id")
        val ASSIGNED_BUS_NUMBER_KEY = stringPreferencesKey("assigned_bus_number")
        val ASSIGNED_ROUTE_ID_KEY = stringPreferencesKey("assigned_route_id")
        val ASSIGNED_ROUTE_NAME_KEY = stringPreferencesKey("assigned_route_name")
    }
}
