package com.indianservers.busdriver.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.indianservers.busdriver.domain.model.BusLocation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.trackingStateDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bus_driver_tracking_state"
)

class TrackingStatePreferences(context: Context) {
    private val dataStore = context.applicationContext.trackingStateDataStore

    val isTrackingActiveFlow: Flow<Boolean> = dataStore.data.map {
        it[IS_LOCAL_TRACKING_ACTIVE_KEY] ?: false
    }

    val lastKnownLocationFlow: Flow<BusLocation?> = dataStore.data.map { preferences ->
        val latitude = preferences[LAST_KNOWN_LATITUDE_KEY]
        val longitude = preferences[LAST_KNOWN_LONGITUDE_KEY]
        val recordedAt = preferences[LAST_KNOWN_RECORDED_AT_KEY]
        if (latitude != null && longitude != null && recordedAt != null) {
            BusLocation(
                latitude = latitude,
                longitude = longitude,
                accuracyMeters = preferences[LAST_KNOWN_ACCURACY_KEY],
                speedMetersPerSecond = null,
                bearingDegrees = null,
                altitudeMeters = null,
                recordedAtMillis = recordedAt,
                provider = null
            )
        } else {
            null
        }
    }

    suspend fun markTrackingStarted(startedAtMillis: Long) {
        dataStore.edit {
            it[IS_LOCAL_TRACKING_ACTIVE_KEY] = true
            it[LAST_TRACKING_STARTED_AT_KEY] = startedAtMillis
        }
    }

    suspend fun markTrackingStopped(stoppedAtMillis: Long) {
        dataStore.edit {
            it[IS_LOCAL_TRACKING_ACTIVE_KEY] = false
            it[LAST_TRACKING_STOPPED_AT_KEY] = stoppedAtMillis
        }
    }

    suspend fun saveLastKnownLocation(location: BusLocation) {
        dataStore.edit {
            it[LAST_KNOWN_LATITUDE_KEY] = location.latitude
            it[LAST_KNOWN_LONGITUDE_KEY] = location.longitude
            location.accuracyMeters?.let { accuracy -> it[LAST_KNOWN_ACCURACY_KEY] = accuracy }
            it[LAST_KNOWN_RECORDED_AT_KEY] = location.recordedAtMillis
        }
    }

    suspend fun clearTrackingState() {
        dataStore.edit { it.clear() }
    }

    private companion object {
        val IS_LOCAL_TRACKING_ACTIVE_KEY = booleanPreferencesKey("is_local_tracking_active")
        val LAST_TRACKING_STARTED_AT_KEY = longPreferencesKey("last_tracking_started_at")
        val LAST_TRACKING_STOPPED_AT_KEY = longPreferencesKey("last_tracking_stopped_at")
        val LAST_KNOWN_LATITUDE_KEY = doublePreferencesKey("last_known_latitude")
        val LAST_KNOWN_LONGITUDE_KEY = doublePreferencesKey("last_known_longitude")
        val LAST_KNOWN_ACCURACY_KEY = floatPreferencesKey("last_known_accuracy")
        val LAST_KNOWN_RECORDED_AT_KEY = longPreferencesKey("last_known_recorded_at")
    }
}
