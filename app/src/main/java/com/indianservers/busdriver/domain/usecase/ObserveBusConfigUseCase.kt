package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.BusConfigRepository

class ObserveBusConfigUseCase(
    private val busConfigRepository: BusConfigRepository
) {
    operator fun invoke(busId: String) = busConfigRepository.observeBusConfig(busId)
}
