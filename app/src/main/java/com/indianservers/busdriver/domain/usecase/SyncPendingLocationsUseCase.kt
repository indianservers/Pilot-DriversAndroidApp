package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.SyncRepository

class SyncPendingLocationsUseCase(
    private val syncRepository: SyncRepository
) {
    suspend operator fun invoke() = syncRepository.syncPendingLocations()
}
