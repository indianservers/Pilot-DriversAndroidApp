package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.BusConfigRepository
import com.indianservers.busdriver.domain.model.BusConfig

class UpdateBusConfigUseCase(
    private val busConfigRepository: BusConfigRepository
) {
    suspend operator fun invoke(config: BusConfig) = busConfigRepository.updateBusConfig(config)
}
