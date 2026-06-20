package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.TripRepository

class ObserveActiveTripUseCase(private val tripRepository: TripRepository) {
    operator fun invoke(busId: String) = tripRepository.observeActiveTrip(busId)
}
