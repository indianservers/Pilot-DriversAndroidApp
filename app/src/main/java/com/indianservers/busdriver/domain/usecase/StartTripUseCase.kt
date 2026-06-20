package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.TripRepository
import com.indianservers.busdriver.domain.model.BusLocation
import com.indianservers.busdriver.domain.model.TripType

class StartTripUseCase(private val tripRepository: TripRepository) {
    suspend operator fun invoke(tripType: TripType, startLocation: BusLocation?) =
        tripRepository.startTrip(tripType, startLocation)
}
