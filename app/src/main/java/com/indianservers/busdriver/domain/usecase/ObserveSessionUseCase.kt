package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.preferences.SessionManager

class ObserveSessionUseCase(
    private val sessionManager: SessionManager
) {
    operator fun invoke() = sessionManager.sessionFlow
}
