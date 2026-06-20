package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.DriverMessageRepository

class FetchLatestDriverMessageUseCase(
    private val driverMessageRepository: DriverMessageRepository
) {
    suspend operator fun invoke() = driverMessageRepository.fetchLatestMessage()
}
