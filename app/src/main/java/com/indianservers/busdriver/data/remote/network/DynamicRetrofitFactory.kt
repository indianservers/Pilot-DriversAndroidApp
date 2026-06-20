package com.indianservers.busdriver.data.remote.network

import com.indianservers.busdriver.data.preferences.SettingsPreferences
import com.indianservers.busdriver.data.remote.interceptor.AuthInterceptor
import com.indianservers.busdriver.utils.DeviceUtils
import kotlinx.coroutines.flow.first
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class DynamicRetrofitFactory(
    private val settingsPreferences: SettingsPreferences,
    private val tokenProvider: TokenProvider,
    private val deviceUtils: DeviceUtils
) {
    private val okHttpClient: OkHttpClient by lazy {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }

        OkHttpClient.Builder()
            .addInterceptor(
                AuthInterceptor(
                    tokenProvider = tokenProvider,
                    deviceUtils = deviceUtils
                )
            )
            .addInterceptor(ApiDiagnosticsInterceptor())
            .addInterceptor(loggingInterceptor)
            .let { ApiTimeoutPolicy.applyDefaultTimeouts(it) }
            .build()
    }

    private val healthOkHttpClient: OkHttpClient by lazy {
        okHttpClient.newBuilder()
            .let { ApiTimeoutPolicy.applyHealthTimeouts(it) }
            .build()
    }

    suspend fun createRetrofit(): Retrofit {
        val baseUrl = settingsPreferences.baseUrlFlow.first()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    suspend fun createHealthRetrofit(): Retrofit {
        val baseUrl = settingsPreferences.baseUrlFlow.first()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(healthOkHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}
