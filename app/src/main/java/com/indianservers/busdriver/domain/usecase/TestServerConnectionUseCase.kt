package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.DiagnosticsRepository

class TestServerConnectionUseCase(
    private val diagnosticsRepository: DiagnosticsRepository
) {
    suspend operator fun invoke() = diagnosticsRepository.testServerConnection()
}
