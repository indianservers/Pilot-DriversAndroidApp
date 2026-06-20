package com.indianservers.busdriver.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.indianservers.busdriver.domain.model.BroadcastAck
import com.indianservers.busdriver.domain.model.BroadcastState
import com.indianservers.busdriver.domain.model.BroadcastStatus
import com.indianservers.busdriver.domain.model.BusLocation
import com.indianservers.busdriver.utils.DateTimeUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.broadcastStateDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bus_driver_broadcast_state"
)

class BroadcastStatePreferences(context: Context) {
    private val dataStore = context.applicationContext.broadcastStateDataStore

    val broadcastStateFlow: Flow<BroadcastState> = dataStore.data.map { preferences ->
        BroadcastState(
            status = preferences[STATUS_KEY]?.let { runCatching { BroadcastStatus.valueOf(it) }.getOrNull() }
                ?: BroadcastStatus.IDLE,
            isBroadcastingEnabled = preferences[BROADCASTING_ENABLED_KEY] ?: false,
            temporaryTripId = preferences[TEMPORARY_TRIP_ID_KEY],
            lastSentLocation = buildLastSentLocation(preferences),
            lastSentAtMillis = preferences[LAST_SENT_AT_MILLIS_KEY],
            lastAttemptAtMillis = preferences[LAST_ATTEMPT_AT_MILLIS_KEY],
            lastAck = buildAck(preferences),
            lastFailureMessage = preferences[LAST_FAILURE_MESSAGE_KEY],
            lastDecisionReason = preferences[LAST_DECISION_REASON_KEY],
            currentSequenceNo = preferences[CURRENT_SEQUENCE_NO_KEY] ?: 0L,
            totalSentCount = preferences[TOTAL_SENT_COUNT_KEY] ?: 0L,
            totalFailedCount = preferences[TOTAL_FAILED_COUNT_KEY] ?: 0L
        )
    }

    suspend fun setBroadcastingEnabled(enabled: Boolean) {
        dataStore.edit {
            it[BROADCASTING_ENABLED_KEY] = enabled
            it[STATUS_KEY] = if (enabled) BroadcastStatus.READY.name else BroadcastStatus.DISABLED.name
        }
    }

    suspend fun getOrCreateTemporaryTripId(busId: String): String {
        val existing = dataStore.data.map { it[TEMPORARY_TRIP_ID_KEY] }.first()
        if (!existing.isNullOrBlank()) return existing
        val tripId = "LOCAL_TRIP_${busId}_${DateTimeUtils.formatForTripId(System.currentTimeMillis())}"
        dataStore.edit { it[TEMPORARY_TRIP_ID_KEY] = tripId }
        return tripId
    }

    suspend fun getCurrentSequenceNo(): Long {
        return dataStore.data.map { it[CURRENT_SEQUENCE_NO_KEY] ?: 0L }.first()
    }

    suspend fun incrementAndGetSequenceNo(): Long {
        var next = 0L
        dataStore.edit {
            next = (it[CURRENT_SEQUENCE_NO_KEY] ?: 0L) + 1L
            it[CURRENT_SEQUENCE_NO_KEY] = next
        }
        return next
    }

    suspend fun saveLastSent(location: BusLocation, sequenceNo: Long, sentAtMillis: Long) {
        dataStore.edit {
            it[STATUS_KEY] = BroadcastStatus.SENT.name
            it[LAST_SENT_LATITUDE_KEY] = location.latitude
            it[LAST_SENT_LONGITUDE_KEY] = location.longitude
            location.accuracyMeters?.let { accuracy -> it[LAST_SENT_ACCURACY_KEY] = accuracy }
            it[LAST_SENT_RECORDED_AT_KEY] = location.recordedAtMillis
            it[LAST_SENT_AT_MILLIS_KEY] = sentAtMillis
            it[CURRENT_SEQUENCE_NO_KEY] = sequenceNo
            it[TOTAL_SENT_COUNT_KEY] = (it[TOTAL_SENT_COUNT_KEY] ?: 0L) + 1L
            it.remove(LAST_FAILURE_MESSAGE_KEY)
        }
    }

    suspend fun saveLastAttempt(atMillis: Long) {
        dataStore.edit {
            it[STATUS_KEY] = BroadcastStatus.SENDING.name
            it[LAST_ATTEMPT_AT_MILLIS_KEY] = atMillis
        }
    }

    suspend fun saveAck(ack: BroadcastAck) {
        dataStore.edit {
            it[LAST_ACK_SEQUENCE_NO_KEY] = ack.acceptedSequenceNo ?: -1L
            ack.serverTime?.let { serverTime -> it[LAST_ACK_SERVER_TIME_KEY] = serverTime }
            it[LAST_ACK_RECEIVED_AT_MILLIS_KEY] = ack.receivedAtMillis
        }
    }

    suspend fun saveFailure(message: String) {
        dataStore.edit {
            it[STATUS_KEY] = BroadcastStatus.FAILED.name
            it[LAST_FAILURE_MESSAGE_KEY] = message
        }
    }

    suspend fun saveDecisionReason(reason: String) {
        dataStore.edit {
            it[LAST_DECISION_REASON_KEY] = reason
            if ((it[BROADCASTING_ENABLED_KEY] ?: false) && reason.startsWith("Throttled")) {
                it[STATUS_KEY] = BroadcastStatus.THROTTLED.name
            }
        }
    }

    suspend fun saveStatus(status: BroadcastStatus) {
        dataStore.edit { it[STATUS_KEY] = status.name }
    }

    suspend fun incrementFailedCount() {
        dataStore.edit { it[TOTAL_FAILED_COUNT_KEY] = (it[TOTAL_FAILED_COUNT_KEY] ?: 0L) + 1L }
    }

    suspend fun resetForNewTrip(busId: String) {
        val tripId = "LOCAL_TRIP_${busId}_${DateTimeUtils.formatForTripId(System.currentTimeMillis())}"
        dataStore.edit {
            it[TEMPORARY_TRIP_ID_KEY] = tripId
            it[CURRENT_SEQUENCE_NO_KEY] = 0L
            it.remove(LAST_SENT_LATITUDE_KEY)
            it.remove(LAST_SENT_LONGITUDE_KEY)
            it.remove(LAST_SENT_ACCURACY_KEY)
            it.remove(LAST_SENT_RECORDED_AT_KEY)
            it.remove(LAST_SENT_AT_MILLIS_KEY)
            it.remove(LAST_ACK_SEQUENCE_NO_KEY)
            it.remove(LAST_ACK_SERVER_TIME_KEY)
            it.remove(LAST_ACK_RECEIVED_AT_MILLIS_KEY)
        }
    }

    suspend fun clearBroadcastState() {
        dataStore.edit { it.clear() }
    }

    private fun buildLastSentLocation(preferences: Preferences): BusLocation? {
        val latitude = preferences[LAST_SENT_LATITUDE_KEY]
        val longitude = preferences[LAST_SENT_LONGITUDE_KEY]
        val recordedAt = preferences[LAST_SENT_RECORDED_AT_KEY]
        return if (latitude != null && longitude != null && recordedAt != null) {
            BusLocation(
                latitude = latitude,
                longitude = longitude,
                accuracyMeters = preferences[LAST_SENT_ACCURACY_KEY],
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

    private fun buildAck(preferences: Preferences): BroadcastAck? {
        val receivedAt = preferences[LAST_ACK_RECEIVED_AT_MILLIS_KEY] ?: return null
        val sequence = preferences[LAST_ACK_SEQUENCE_NO_KEY]?.takeIf { it >= 0L }
        return BroadcastAck(
            success = true,
            message = null,
            acceptedSequenceNo = sequence,
            serverTime = preferences[LAST_ACK_SERVER_TIME_KEY],
            receivedAtMillis = receivedAt
        )
    }

    private companion object {
        val BROADCASTING_ENABLED_KEY = booleanPreferencesKey("broadcasting_enabled")
        val STATUS_KEY = stringPreferencesKey("broadcast_status")
        val TEMPORARY_TRIP_ID_KEY = stringPreferencesKey("temporary_trip_id")
        val CURRENT_SEQUENCE_NO_KEY = longPreferencesKey("current_sequence_no")
        val LAST_SENT_LATITUDE_KEY = doublePreferencesKey("last_sent_latitude")
        val LAST_SENT_LONGITUDE_KEY = doublePreferencesKey("last_sent_longitude")
        val LAST_SENT_ACCURACY_KEY = floatPreferencesKey("last_sent_accuracy")
        val LAST_SENT_RECORDED_AT_KEY = longPreferencesKey("last_sent_recorded_at")
        val LAST_SENT_AT_MILLIS_KEY = longPreferencesKey("last_sent_at_millis")
        val LAST_ATTEMPT_AT_MILLIS_KEY = longPreferencesKey("last_attempt_at_millis")
        val TOTAL_SENT_COUNT_KEY = longPreferencesKey("total_sent_count")
        val TOTAL_FAILED_COUNT_KEY = longPreferencesKey("total_failed_count")
        val LAST_FAILURE_MESSAGE_KEY = stringPreferencesKey("last_failure_message")
        val LAST_DECISION_REASON_KEY = stringPreferencesKey("last_decision_reason")
        val LAST_ACK_SEQUENCE_NO_KEY = longPreferencesKey("last_ack_sequence_no")
        val LAST_ACK_SERVER_TIME_KEY = stringPreferencesKey("last_ack_server_time")
        val LAST_ACK_RECEIVED_AT_MILLIS_KEY = longPreferencesKey("last_ack_received_at_millis")
    }
}
