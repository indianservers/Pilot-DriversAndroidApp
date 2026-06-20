package com.indianservers.busdriver.data.remote.interceptor

import com.indianservers.busdriver.data.remote.network.TokenProvider
import com.indianservers.busdriver.utils.DeviceUtils
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val tokenProvider: TokenProvider,
    private val deviceUtils: DeviceUtils
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = tokenProvider.getTokenBlockingOrNull()

        val requestBuilder = original.newBuilder()
            .header("Accept", "application/json")
            .header("X-App-Version", deviceUtils.getAppVersion())
            .header("X-Device-Id", deviceUtils.getDeviceId())
            .header("X-Device-Model", deviceUtils.getDeviceModel())

        if (!token.isNullOrBlank()) {
            requestBuilder.header("Authorization", "Bearer $token")
        }

        val request = requestBuilder
            .build()
        return chain.proceed(request)
    }
}
