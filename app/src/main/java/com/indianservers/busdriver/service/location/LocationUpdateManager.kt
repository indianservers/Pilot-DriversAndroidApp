package com.indianservers.busdriver.service.location

import com.indianservers.busdriver.domain.model.BusLocation
import com.indianservers.busdriver.domain.model.LocationTrackingStatus
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

object LocationUpdateManager {
    val rawLocationFlow = MutableSharedFlow<BusLocation>(extraBufferCapacity = 16)
    val trackingStatusFlow = MutableStateFlow(LocationTrackingStatus.STOPPED)
    val validationMessageFlow = MutableSharedFlow<String>(extraBufferCapacity = 8)
}
