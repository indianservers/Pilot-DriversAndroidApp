package com.indianservers.busdriver.data.remote.api

import com.indianservers.busdriver.data.remote.dto.HealthCheckResponseDto
import retrofit2.Response
import retrofit2.http.GET

interface HealthApiService {
    @GET("v1/health")
    suspend fun healthCheck(): Response<HealthCheckResponseDto>
}
