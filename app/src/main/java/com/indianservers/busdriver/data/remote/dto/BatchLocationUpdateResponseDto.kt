package com.indianservers.busdriver.data.remote.dto

data class BatchLocationUpdateResponseDto(
    val success: Boolean,
    val message: String?,
    val accepted_sequence_numbers: List<Long>?,
    val rejected_sequence_numbers: List<Long>?,
    val server_time: String?
)
