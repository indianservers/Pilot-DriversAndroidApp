package com.indianservers.busdriver.domain.model

enum class LocationTrackingStatus {
    NOT_READY,
    PERMISSION_REQUIRED,
    GPS_DISABLED,
    READY,
    STARTING,
    RUNNING,
    STOPPING,
    STOPPED,
    ERROR
}
