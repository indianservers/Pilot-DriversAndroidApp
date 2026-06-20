package com.indianservers.busdriver.data.remote.api

import com.indianservers.busdriver.data.remote.dto.PauseTripRequestDto
import com.indianservers.busdriver.data.remote.dto.ResumeTripRequestDto
import com.indianservers.busdriver.data.remote.dto.StartTripRequestDto
import com.indianservers.busdriver.data.remote.dto.StartTripResponseDto
import com.indianservers.busdriver.data.remote.dto.StopTripRequestDto
import com.indianservers.busdriver.data.remote.dto.TripActionResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface TripApiService {
    @POST("v1/trip/start")
    suspend fun startTrip(@Body request: StartTripRequestDto): Response<StartTripResponseDto>

    @POST("v1/trip/pause")
    suspend fun pauseTrip(@Body request: PauseTripRequestDto): Response<TripActionResponseDto>

    @POST("v1/trip/resume")
    suspend fun resumeTrip(@Body request: ResumeTripRequestDto): Response<TripActionResponseDto>

    @POST("v1/trip/stop")
    suspend fun stopTrip(@Body request: StopTripRequestDto): Response<TripActionResponseDto>
}
