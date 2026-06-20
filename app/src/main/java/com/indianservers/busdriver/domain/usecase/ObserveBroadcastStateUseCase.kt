package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.LocationBroadcastRepository

class ObserveBroadcastStateUseCase(
    private val locationBroadcastRepository: LocationBroadcastRepository
) {
    operator fun invoke() = locationBroadcastRepository.broadcastStateFlow
}
