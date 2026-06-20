package com.indianservers.busdriver.data.remote.api

import com.indianservers.busdriver.data.remote.dto.GenericApiResponseDto
import com.indianservers.busdriver.data.remote.dto.LoginRequestDto
import com.indianservers.busdriver.data.remote.dto.LoginResponseDto
import com.indianservers.busdriver.data.remote.dto.LogoutRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthApiService {
    @POST("v1/driver/login")
    suspend fun login(@Body request: LoginRequestDto): Response<LoginResponseDto>

    @POST("v1/driver/logout")
    suspend fun logout(@Body request: LogoutRequestDto): Response<GenericApiResponseDto>
}
