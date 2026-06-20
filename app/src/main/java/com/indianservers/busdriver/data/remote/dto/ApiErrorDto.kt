package com.indianservers.busdriver.data.remote.dto

data class ApiErrorDto(
    val success: Boolean?,
    val message: String?,
    val error: String?,
    val code: String?,
    val reset_after_seconds: Int?
)
