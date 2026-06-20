package com.indianservers.busdriver.data.remote.network

import okhttp3.Interceptor
import okhttp3.Response
import java.util.concurrent.atomic.AtomicReference

class ApiDiagnosticsInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val startedAt = System.nanoTime()
        val response = chain.proceed(request)
        val durationMs = (System.nanoTime() - startedAt) / 1_000_000L
        latest.set(
            RequestDiagnostic(
                path = request.url.encodedPath,
                httpCode = response.code,
                durationMs = durationMs,
                requestBodyBytes = request.body?.contentLength()?.takeIf { it >= 0L },
                responseBodyBytes = response.body?.contentLength()?.takeIf { it >= 0L }
            )
        )
        return response
    }

    companion object {
        private val latest = AtomicReference<RequestDiagnostic?>()
        fun latestDiagnostic(): RequestDiagnostic? = latest.get()
    }
}

data class RequestDiagnostic(
    val path: String,
    val httpCode: Int,
    val durationMs: Long,
    val requestBodyBytes: Long?,
    val responseBodyBytes: Long?
)
