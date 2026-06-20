package com.indianservers.busdriver.domain.model

enum class BroadcastStatus {
    IDLE,
    READY,
    THROTTLED,
    SENDING,
    SENT,
    FAILED,
    OFFLINE,
    DISABLED,
    ERROR
}
