package com.indianservers.busdriver.data.remote.network

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

object ApiTimeoutPolicy {
    fun applyDefaultTimeouts(builder: OkHttpClient.Builder): OkHttpClient.Builder {
        return builder
            .connectTimeout(NetworkConfig.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(NetworkConfig.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(NetworkConfig.WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
    }

    fun applyHealthTimeouts(builder: OkHttpClient.Builder): OkHttpClient.Builder {
        return builder
            .connectTimeout(NetworkConfig.HEALTH_CHECK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(NetworkConfig.HEALTH_CHECK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(NetworkConfig.HEALTH_CHECK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
    }
}
