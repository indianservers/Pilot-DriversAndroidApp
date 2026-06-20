package com.indianservers.busdriver.data.repository

import com.indianservers.busdriver.data.preferences.SessionManager
import com.indianservers.busdriver.data.remote.api.AuthApiService
import com.indianservers.busdriver.data.remote.dto.AssignedBusDto
import com.indianservers.busdriver.data.remote.dto.DriverDto
import com.indianservers.busdriver.data.remote.dto.LoginRequestDto
import com.indianservers.busdriver.data.remote.dto.LogoutRequestDto
import com.indianservers.busdriver.data.remote.network.ApiResult
import com.indianservers.busdriver.data.remote.network.DynamicRetrofitFactory
import com.indianservers.busdriver.domain.model.AssignedBus
import com.indianservers.busdriver.domain.model.Driver
import com.indianservers.busdriver.domain.model.DriverSession
import com.indianservers.busdriver.domain.model.LoginCredentials
import com.indianservers.busdriver.utils.DeviceUtils
import com.indianservers.busdriver.utils.ValidationUtils
import java.io.IOException

class AuthRepository(
    private val dynamicRetrofitFactory: DynamicRetrofitFactory,
    private val sessionManager: SessionManager,
    private val deviceUtils: DeviceUtils
) {
    suspend fun login(credentials: LoginCredentials): ApiResult<DriverSession> {
        val validatedCredentials = ValidationUtils.validateLoginCredentials(
            schoolCode = credentials.schoolCode,
            username = credentials.username,
            password = credentials.password
        ).getOrElse { throwable ->
            return ApiResult.Error(throwable.message ?: "Enter valid login details.")
        }

        return try {
            val authApi = dynamicRetrofitFactory.createRetrofit().create(AuthApiService::class.java)
            val response = authApi.login(
                LoginRequestDto(
                    school_code = validatedCredentials.schoolCode,
                    username = validatedCredentials.username,
                    password = validatedCredentials.password,
                    device_id = deviceUtils.getDeviceId(),
                    device_model = deviceUtils.getDeviceModel(),
                    app_version = deviceUtils.getAppVersion()
                )
            )

            if (!response.isSuccessful) {
                return ApiResult.Error(
                    message = messageForHttpCode(response.code()),
                    code = response.code()
                )
            }

            val body = response.body()
                ?: return ApiResult.Error("Invalid response from server.")

            if (!body.success) {
                return ApiResult.Error(body.message ?: "Login failed. Please check your details.")
            }

            val token = body.token
            if (token.isNullOrBlank()) {
                return ApiResult.Error("Invalid response: missing access token.")
            }

            val driver = body.driver?.toDomain()
                ?: return ApiResult.Error("Invalid response: missing driver profile.")

            val assignedBuses = body.assigned_buses.orEmpty().mapNotNull { it.toDomainOrNull() }
            val session = DriverSession(
                isLoggedIn = true,
                accessToken = token,
                refreshToken = body.refresh_token,
                schoolCode = validatedCredentials.schoolCode,
                driver = driver,
                assignedBuses = assignedBuses
            )

            sessionManager.saveSession(
                schoolCode = validatedCredentials.schoolCode,
                accessToken = token,
                refreshToken = body.refresh_token,
                driver = driver,
                assignedBuses = assignedBuses
            )

            ApiResult.Success(session)
        } catch (exception: IOException) {
            ApiResult.Error(
                message = "Unable to reach server. Please check your connection or API URL.",
                throwable = exception
            )
        } catch (exception: Exception) {
            ApiResult.Error(
                message = exception.message ?: "Login failed. Please try again.",
                throwable = exception
            )
        }
    }

    suspend fun logout(): ApiResult<Unit> {
        val currentSession = sessionManager.getCurrentSession()
        var remoteWarning: String? = null

        if (currentSession.isLoggedIn) {
            try {
                val schoolCode = currentSession.schoolCode
                val driverId = currentSession.driver?.driverId
                if (!schoolCode.isNullOrBlank() && !driverId.isNullOrBlank()) {
                    val authApi = dynamicRetrofitFactory.createRetrofit().create(AuthApiService::class.java)
                    val response = authApi.logout(
                        LogoutRequestDto(
                            school_code = schoolCode,
                            driver_id = driverId,
                            device_id = deviceUtils.getDeviceId()
                        )
                    )

                    if (!response.isSuccessful) {
                        remoteWarning = messageForHttpCode(response.code())
                    } else if (response.body()?.success != true) {
                        remoteWarning = response.body()?.message ?: "Server logout was not confirmed."
                    }
                }
            } catch (exception: Exception) {
                remoteWarning = "Could not contact server for logout. Local session was cleared."
            }
        }

        sessionManager.clearSession()
        return if (remoteWarning == null) {
            ApiResult.Success(Unit)
        } else {
            ApiResult.Error(remoteWarning)
        }
    }

    private fun messageForHttpCode(code: Int): String {
        return when (code) {
            // TODO Phase 3 or later: Implement refresh token endpoint and retry original request.
            401 -> "Invalid credentials or session expired. Please login again."
            429 -> "Server rate limit reached. App will retry later."
            in 500..599 -> "Server error. Please try again later."
            else -> "Request failed with code $code."
        }
    }

    private fun DriverDto.toDomain(): Driver {
        return Driver(
            driverId = driver_id,
            name = name,
            mobile = mobile
        )
    }

    private fun AssignedBusDto.toDomainOrNull(): AssignedBus? {
        if (bus_id.isBlank() || bus_number.isBlank()) return null
        return AssignedBus(
            busId = bus_id,
            busNumber = bus_number,
            routeId = route_id,
            routeName = route_name
        )
    }
}
