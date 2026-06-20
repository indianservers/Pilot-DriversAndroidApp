package com.indianservers.busdriver.data.remote.network

import com.indianservers.busdriver.data.preferences.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TokenProvider(
    sessionManager: SessionManager,
    appScope: CoroutineScope
) {
    private val tokenState = MutableStateFlow<String?>(null)
    val tokenFlow = tokenState.asStateFlow()

    init {
        appScope.launch {
            sessionManager.sessionFlow.collect { session ->
                tokenState.value = session.accessToken
            }
        }
    }

    fun getTokenBlockingOrNull(): String? = tokenState.value
}
