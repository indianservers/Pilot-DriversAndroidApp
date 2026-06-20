package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.SafetySyncRepository

class SyncPendingSafetyEventsUseCase(
    private val safetySyncRepository: SafetySyncRepository
) {
    suspend operator fun invoke() = safetySyncRepository.syncPendingSafetyEvents()
}
