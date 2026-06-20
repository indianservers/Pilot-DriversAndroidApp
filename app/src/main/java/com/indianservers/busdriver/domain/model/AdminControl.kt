package com.indianservers.busdriver.domain.model

data class AdminControl(
    val type: AdminControlType,
    val reason: String?,
    val trackingConfigOverride: TrackingConfig? = null
)
