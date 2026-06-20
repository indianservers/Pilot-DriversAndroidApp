package com.indianservers.busdriver.domain.model

sealed class LocationValidationResult {
    data object Valid : LocationValidationResult()
    data class Invalid(val reason: String) : LocationValidationResult()
}
