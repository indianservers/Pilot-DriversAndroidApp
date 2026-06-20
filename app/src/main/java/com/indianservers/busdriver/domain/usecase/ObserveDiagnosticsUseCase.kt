package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.DiagnosticsRepository

class ObserveDiagnosticsUseCase(
    private val diagnosticsRepository: DiagnosticsRepository
) {
    operator fun invoke() = diagnosticsRepository.diagnosticsFlow
}
