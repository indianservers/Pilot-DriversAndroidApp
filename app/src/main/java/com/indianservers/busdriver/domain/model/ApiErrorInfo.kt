package com.indianservers.busdriver.domain.model

data class ApiErrorInfo(
    val httpCode: Int?,
    val errorCode: String?,
    val message: String,
    val isRetryable: Boolean,
    val rawBodySizeBytes: Long?
)
