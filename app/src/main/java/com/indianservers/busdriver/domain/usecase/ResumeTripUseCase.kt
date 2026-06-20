package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.TripRepository

class ResumeTripUseCase(private val tripRepository: TripRepository) {
    suspend operator fun invoke() = tripRepository.resumeTrip()
}
