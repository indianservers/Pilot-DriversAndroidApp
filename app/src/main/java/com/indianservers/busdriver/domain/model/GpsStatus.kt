package com.indianservers.busdriver.domain.model

data class GpsStatus(
    val isLocationEnabled: Boolean,
    val isGpsProviderEnabled: Boolean,
    val isNetworkProviderEnabled: Boolean
)
