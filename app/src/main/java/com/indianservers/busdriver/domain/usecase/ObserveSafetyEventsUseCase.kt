package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.SafetyRepository

class ObserveSafetyEventsUseCase(
    private val safetyRepository: SafetyRepository
) {
    operator fun invoke() = safetyRepository.observeLatestSafetyEvent()
}
