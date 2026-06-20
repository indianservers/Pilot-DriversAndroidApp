package com.indianservers.busdriver.domain.model

data class NetworkDiagnosticResult(
    val isConnected: Boolean,
    val networkType: String?,
    val canReachServer: Boolean,
    val latencyMs: Long?,
    val message: String?
)
