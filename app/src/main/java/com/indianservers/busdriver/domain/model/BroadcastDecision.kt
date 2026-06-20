package com.indianservers.busdriver.domain.model

sealed class BroadcastDecision {
    data class ShouldSend(val reason: String) : BroadcastDecision()
    data class DoNotSend(val reason: String) : BroadcastDecision()
}
