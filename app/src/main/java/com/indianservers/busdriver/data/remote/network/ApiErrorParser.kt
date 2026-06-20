package com.indianservers.busdriver.data.remote.network

import com.google.gson.Gson
import com.indianservers.busdriver.data.remote.dto.ApiErrorDto
import com.indianservers.busdriver.domain.model.ApiErrorInfo
import java.io.IOException
import java.net.SocketTimeoutException

class ApiErrorParser(
    private val gson: Gson = Gson()
) {
    fun parseError(
        httpCode: Int?,
        errorBody: String?,
        throwable: Throwable?
    ): ApiErrorInfo {
        val safeBody = errorBody?.take(NetworkConfig.MAX_ERROR_BODY_BYTES.toInt())
        val dto = safeBody?.let { runCatching { gson.fromJson(it, ApiErrorDto::class.java) }.getOrNull() }
        val retryable = when {
            throwable is SocketTimeoutException || throwable is IOException -> true
            httpCode == 408 || httpCode == 429 -> true
            httpCode in listOf(500, 502, 503, 504) -> true
            else -> false
        }
        val message = dto?.message ?: dto?.error ?: friendlyMessage(httpCode, throwable)
        return ApiErrorInfo(
            httpCode = httpCode,
            errorCode = dto?.code ?: dto?.error,
            message = message,
            isRetryable = retryable,
            rawBodySizeBytes = errorBody?.toByteArray(Charsets.UTF_8)?.size?.toLong()
        )
    }

    private fun friendlyMessage(httpCode: Int?, throwable: Throwable?): String {
        return when {
            throwable is SocketTimeoutException || throwable is IOException ->
                "Server unreachable. Please check API URL or internet."
            httpCode == 401 -> "Session expired. Please login again."
            httpCode == 403 -> "Request rejected by server."
            httpCode == 404 -> "API endpoint not found. Please verify server URL."
            httpCode == 408 -> "Server timeout. App will retry later."
            httpCode == 429 -> "Server is busy. App will retry later."
            httpCode == 422 -> "Request rejected by server."
            httpCode in listOf(500, 502, 503, 504) -> "Server is busy. App will retry later."
            httpCode != null -> "Request failed with code $httpCode."
            else -> "Server unreachable. Please check API URL or internet."
        }
    }
}
