package com.indianservers.busdriver.data.remote.api

import com.indianservers.busdriver.data.remote.dto.EmergencyAlertRequestDto
import com.indianservers.busdriver.data.remote.dto.SafetyEventResponseDto
import com.indianservers.busdriver.data.remote.dto.SafetyStatusUpdateRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface SafetyApiService {
    @POST("v1/bus/emergency")
    suspend fun sendEmergencyAlert(
        @Body request: EmergencyAlertRequestDto
    ): Response<SafetyEventResponseDto>

    @POST("v1/bus/status/update")
    suspend fun sendBusStatusUpdate(
        @Body request: SafetyStatusUpdateRequestDto
    ): Response<SafetyEventResponseDto>
}
