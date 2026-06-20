package com.indianservers.busdriver.data.remote.api

import com.indianservers.busdriver.data.remote.dto.DriverMessageResponseDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface DriverMessageApiService {
    @GET("v1/driver/messages/latest")
    suspend fun getLatestDriverMessage(
        @Query("school_code") schoolCode: String,
        @Query("driver_id") driverId: String,
        @Query("bus_id") busId: String
    ): Response<DriverMessageResponseDto>
}
