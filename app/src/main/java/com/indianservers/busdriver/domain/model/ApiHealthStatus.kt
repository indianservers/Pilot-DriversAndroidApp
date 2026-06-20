package com.indianservers.busdriver.domain.model

enum class ApiHealthStatus {
    UNKNOWN,
    CHECKING,
    HEALTHY,
    DEGRADED,
    UNREACHABLE,
    UNAUTHORIZED,
    RATE_LIMITED,
    ERROR
}
