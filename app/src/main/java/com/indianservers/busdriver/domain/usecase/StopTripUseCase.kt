package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.TripRepository
import com.indianservers.busdriver.domain.model.BusLocation

class StopTripUseCase(private val tripRepository: TripRepository) {
    suspend operator fun invoke(endLocation: BusLocation?, totalDistanceMeters: Float?) =
        tripRepository.stopTrip(endLocation, totalDistanceMeters)
}
