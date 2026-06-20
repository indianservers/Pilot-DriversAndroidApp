package com.indianservers.busdriver.data.remote.dto

data class LoginRequestDto(
    val school_code: String,
    val username: String,
    val password: String,
    val device_id: String,
    val device_model: String,
    val app_version: String
)
