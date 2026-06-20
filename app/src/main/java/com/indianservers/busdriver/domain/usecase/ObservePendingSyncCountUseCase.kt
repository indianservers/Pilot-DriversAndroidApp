package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.LocationQueueRepository

class ObservePendingSyncCountUseCase(
    private val locationQueueRepository: LocationQueueRepository
) {
    operator fun invoke() = locationQueueRepository.observePendingCount()
}
