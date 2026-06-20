package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.AuthRepository

class LogoutUseCase(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke() = authRepository.logout()
}
