package com.indianservers.busdriver.domain.model

data class DriverSession(
    val isLoggedIn: Boolean,
    val accessToken: String?,
    val refreshToken: String?,
    val schoolCode: String?,
    val driver: Driver?,
    val assignedBuses: List<AssignedBus>
) {
    companion object {
        val Empty = DriverSession(
            isLoggedIn = false,
            accessToken = null,
            refreshToken = null,
            schoolCode = null,
            driver = null,
            assignedBuses = emptyList()
        )
    }
}
