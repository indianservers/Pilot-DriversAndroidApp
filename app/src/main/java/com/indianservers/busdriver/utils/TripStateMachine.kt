package com.indianservers.busdriver.utils

import com.indianservers.busdriver.domain.model.TripStatus

class TripStateMachine {
    fun canStart(current: TripStatus?): Boolean {
        return current == null ||
            current == TripStatus.NOT_STARTED ||
            current == TripStatus.STOPPED ||
            current == TripStatus.FAILED
    }

    fun canPause(current: TripStatus): Boolean = current == TripStatus.RUNNING

    fun canResume(current: TripStatus): Boolean = current == TripStatus.PAUSED

    fun canStop(current: TripStatus): Boolean {
        return current == TripStatus.RUNNING || current == TripStatus.PAUSED
    }

    fun validateTransition(from: TripStatus?, to: TripStatus): Result<Unit> {
        val allowed = when (from) {
            null -> to == TripStatus.STARTING || to == TripStatus.NOT_STARTED
            TripStatus.NOT_STARTED -> to == TripStatus.STARTING
            TripStatus.STARTING -> to == TripStatus.RUNNING || to == TripStatus.FAILED
            TripStatus.RUNNING -> to == TripStatus.PAUSING || to == TripStatus.STOPPING
            TripStatus.PAUSING -> to == TripStatus.PAUSED || to == TripStatus.FAILED
            TripStatus.PAUSED -> to == TripStatus.RESUMING || to == TripStatus.STOPPING
            TripStatus.RESUMING -> to == TripStatus.RUNNING || to == TripStatus.FAILED
            TripStatus.STOPPING -> to == TripStatus.STOPPED || to == TripStatus.FAILED
            TripStatus.STOPPED -> false
            TripStatus.FAILED -> to == TripStatus.NOT_STARTED
        }
        return if (allowed) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Invalid trip state transition from $from to $to."))
        }
    }
}
