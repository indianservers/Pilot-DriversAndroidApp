package com.indianservers.busdriver.data.remote.api

import com.indianservers.busdriver.app.ApiConfig
import com.indianservers.busdriver.data.remote.dto.HealthResponseDto
import retrofit2.Response
import retrofit2.http.GET

interface ApiService {
    @GET(ApiConfig.HEALTH_ENDPOINT)
    suspend fun healthCheck(): Response<HealthResponseDto>
}
