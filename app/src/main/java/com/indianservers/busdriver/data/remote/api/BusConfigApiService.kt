package com.indianservers.busdriver.data.remote.api

import com.indianservers.busdriver.data.remote.dto.BusConfigResponseDto
import com.indianservers.busdriver.data.remote.dto.UpdateBusConfigRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface BusConfigApiService {
    @GET("v1/driver/bus-config")
    suspend fun getBusConfig(
        @Query("bus_id") busId: String
    ): Response<BusConfigResponseDto>

    @POST("v1/driver/bus-config/update")
    suspend fun updateBusConfig(
        @Body request: UpdateBusConfigRequestDto
    ): Response<BusConfigResponseDto>
}
