package com.indianservers.busdriver.data.remote.network

object NetworkConfig {
    const val CONNECT_TIMEOUT_SECONDS = 10L
    const val READ_TIMEOUT_SECONDS = 15L
    const val WRITE_TIMEOUT_SECONDS = 15L
    const val HEALTH_CHECK_TIMEOUT_SECONDS = 5L
    const val LOCATION_UPDATE_TIMEOUT_SECONDS = 8L
    const val BATCH_SYNC_TIMEOUT_SECONDS = 20L
    const val MAX_ERROR_BODY_BYTES = 16_384L
}
