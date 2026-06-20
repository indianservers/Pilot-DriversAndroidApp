package com.indianservers.busdriver.data.remote.api

import com.indianservers.busdriver.data.remote.dto.LocationUpdateRequestDto
import com.indianservers.busdriver.data.remote.dto.LocationUpdateResponseDto
import com.indianservers.busdriver.data.remote.dto.BatchLocationUpdateRequestDto
import com.indianservers.busdriver.data.remote.dto.BatchLocationUpdateResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface LocationBroadcastApiService {
    @POST("v1/bus/location/update")
    suspend fun updateLocation(
        @Body request: LocationUpdateRequestDto
    ): Response<LocationUpdateResponseDto>

    @POST("v1/bus/location/batch-update")
    suspend fun batchUpdateLocations(
        @Body request: BatchLocationUpdateRequestDto
    ): Response<BatchLocationUpdateResponseDto>
}
