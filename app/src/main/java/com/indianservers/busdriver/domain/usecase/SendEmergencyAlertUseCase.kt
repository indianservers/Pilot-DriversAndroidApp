package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.SafetyRepository
import com.indianservers.busdriver.domain.model.SafetyEventPriority
import com.indianservers.busdriver.domain.model.SafetyEventType

class SendEmergencyAlertUseCase(
    private val safetyRepository: SafetyRepository
) {
    suspend operator fun invoke(type: SafetyEventType, priority: SafetyEventPriority, message: String?) =
        safetyRepository.sendEmergencyAlert(type, priority, message)
}
