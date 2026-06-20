package com.indianservers.busdriver.logging

object NoOpReleaseLogger {
    fun d(tag: String, message: String, throwable: Throwable? = null) = Unit
    fun i(tag: String, message: String, throwable: Throwable? = null) = Unit
}
