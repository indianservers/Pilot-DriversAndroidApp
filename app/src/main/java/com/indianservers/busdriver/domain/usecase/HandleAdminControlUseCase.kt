package com.indianservers.busdriver.domain.usecase

import com.indianservers.busdriver.data.repository.DriverMessageRepository
import com.indianservers.busdriver.domain.model.AdminControl

class HandleAdminControlUseCase(
    private val driverMessageRepository: DriverMessageRepository
) {
    suspend operator fun invoke(control: AdminControl) = driverMessageRepository.handleAdminControl(control)
}
