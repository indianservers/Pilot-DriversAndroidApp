package com.indianservers.busdriver.data.preferences

import com.indianservers.busdriver.domain.model.AssignedBus
import com.indianservers.busdriver.domain.model.Driver
import com.indianservers.busdriver.domain.model.DriverSession
import com.indianservers.busdriver.security.SecureStorage
import kotlinx.coroutines.flow.Flow

class SessionManager(
    private val sessionPreferences: SessionPreferences,
    private val secureStorage: SecureStorage
) {
    val sessionFlow: Flow<DriverSession> = sessionPreferences.sessionFlow

    suspend fun getAccessToken(): String? = secureStorage.getAccessToken()

    suspend fun getCurrentSession(): DriverSession = sessionPreferences.getCurrentSession()

    suspend fun saveSession(
        schoolCode: String,
        accessToken: String,
        refreshToken: String?,
        driver: Driver,
        assignedBuses: List<AssignedBus>
    ) {
        sessionPreferences.saveSession(
            schoolCode = schoolCode,
            accessToken = accessToken,
            refreshToken = refreshToken,
            driver = driver,
            assignedBuses = assignedBuses
        )
    }

    suspend fun clearSession() {
        sessionPreferences.clearSession()
    }
}
