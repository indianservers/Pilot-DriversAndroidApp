package com.indianservers.busdriver.data.remote.network

import com.indianservers.busdriver.data.remote.api.ApiService

class RetrofitProvider(
    private val dynamicRetrofitFactory: DynamicRetrofitFactory
) {
    suspend fun apiService(): ApiService {
        return dynamicRetrofitFactory.createRetrofit().create(ApiService::class.java)
    }
}
