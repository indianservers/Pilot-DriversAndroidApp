package com.indianservers.busdriver.utils

import com.indianservers.busdriver.data.preferences.BroadcastStatePreferences

class SequenceNumberGenerator(
    private val broadcastStatePreferences: BroadcastStatePreferences
) {
    suspend fun nextSequenceNo(): Long = broadcastStatePreferences.incrementAndGetSequenceNo()

    suspend fun currentSequenceNo(): Long = broadcastStatePreferences.getCurrentSequenceNo()
}
