package com.indianservers.busdriver.data.remote.interceptor

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Placeholder for a future interceptor-based base URL strategy.
 * Phase 1 uses DynamicRetrofitFactory to create Retrofit from the saved URL.
 */
class DynamicBaseUrlInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response = chain.proceed(chain.request())
}
