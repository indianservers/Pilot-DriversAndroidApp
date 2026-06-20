package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.LocationBroadcastRepository
import com.indianservers.busdriver.domain.model.BusLocation

class SendLocationUpdateUseCase(
    private val locationBroadcastRepository: LocationBroadcastRepository
) {
    suspend operator fun invoke(location: BusLocation) = locationBroadcastRepository.sendLocationNow(location)
}
