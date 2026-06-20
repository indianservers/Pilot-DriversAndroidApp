package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.AuthRepository
import com.indianservers.busdriver.domain.model.LoginCredentials

class LoginUseCase(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(credentials: LoginCredentials) = authRepository.login(credentials)
}
