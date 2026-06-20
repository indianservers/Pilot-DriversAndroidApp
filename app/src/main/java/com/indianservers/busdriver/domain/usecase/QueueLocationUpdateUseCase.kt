package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.LocationQueueRepository
import com.indianservers.busdriver.domain.model.LocationBroadcastPayload

class QueueLocationUpdateUseCase(
    private val locationQueueRepository: LocationQueueRepository
) {
    suspend operator fun invoke(payload: LocationBroadcastPayload, reason: String?) =
        locationQueueRepository.enqueueFromBroadcastPayload(payload, reason)
}
