package com.indianservers.busdriver.ui.trip

import com.indianservers.busdriver.domain.model.BusLocation
import com.indianservers.busdriver.domain.model.TripType

data class StartTripUiState(
    val tripType: TripType = TripType.MORNING,
    val isStarting: Boolean = false,
    val driverName: String? = null,
    val busNumber: String? = null,
    val routeName: String? = null,
    val routeId: String? = null,
    val routeStops: String? = null,
    val routeApproximateTime: String? = null,
    val lastKnownLocation: BusLocation? = null,
    val hasPermission: Boolean = false,
    val gpsEnabled: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val startedSuccessfully: Boolean = false
)
