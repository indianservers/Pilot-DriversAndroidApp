package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.BusConfigRepository

class GetBusConfigUseCase(
    private val busConfigRepository: BusConfigRepository
) {
    suspend operator fun invoke() = busConfigRepository.refreshBusConfig()
}
