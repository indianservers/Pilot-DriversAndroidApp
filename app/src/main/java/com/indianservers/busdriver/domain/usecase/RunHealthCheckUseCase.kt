package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.DiagnosticsRepository

class RunHealthCheckUseCase(
    private val diagnosticsRepository: DiagnosticsRepository
) {
    suspend operator fun invoke() = diagnosticsRepository.runHealthCheck()
}
