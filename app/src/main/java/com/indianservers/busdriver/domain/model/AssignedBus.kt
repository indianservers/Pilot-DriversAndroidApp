package com.indianservers.busdriver.domain.model

data class AssignedBus(
    val busId: String,
    val busNumber: String,
    val routeId: String?,
    val routeName: String?
)
