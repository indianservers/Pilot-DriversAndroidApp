package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.LocationQueueRepository

class CleanupSyncedLocationsUseCase(
    private val locationQueueRepository: LocationQueueRepository
) {
    suspend operator fun invoke() = locationQueueRepository.cleanupOldRecords()
}
