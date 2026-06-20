package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.SafetyRepository
import com.indianservers.busdriver.domain.model.SafetyEventType

class SendBusStatusUseCase(
    private val safetyRepository: SafetyRepository
) {
    suspend operator fun invoke(type: SafetyEventType, message: String?) =
        safetyRepository.sendBusStatusUpdate(type, message)
}
