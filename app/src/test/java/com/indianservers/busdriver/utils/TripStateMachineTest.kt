package com.indianservers.busdriver.utils

import com.indianservers.busdriver.domain.model.TripStatus
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TripStateMachineTest {
    private val stateMachine = TripStateMachine()

    @Test
    fun canStartOnlyWhenNoActiveTripExists() {
        assertTrue(stateMachine.canStart(null))
        assertTrue(stateMachine.canStart(TripStatus.STOPPED))
        assertTrue(stateMachine.canStart(TripStatus.FAILED))
        assertFalse(stateMachine.canStart(TripStatus.RUNNING))
        assertFalse(stateMachine.canStart(TripStatus.PAUSED))
    }

    @Test
    fun pauseResumeAndStopFollowLifecycleRules() {
        assertTrue(stateMachine.canPause(TripStatus.RUNNING))
        assertFalse(stateMachine.canPause(TripStatus.PAUSED))

        assertTrue(stateMachine.canResume(TripStatus.PAUSED))
        assertFalse(stateMachine.canResume(TripStatus.RUNNING))

        assertTrue(stateMachine.canStop(TripStatus.RUNNING))
        assertTrue(stateMachine.canStop(TripStatus.PAUSED))
        assertFalse(stateMachine.canStop(TripStatus.NOT_STARTED))
    }

    @Test
    fun validateTransitionRejectsSkippedStates() {
        assertTrue(stateMachine.validateTransition(null, TripStatus.STARTING).isSuccess)
        assertTrue(stateMachine.validateTransition(TripStatus.STARTING, TripStatus.RUNNING).isSuccess)
        assertTrue(stateMachine.validateTransition(TripStatus.RUNNING, TripStatus.PAUSING).isSuccess)
        assertTrue(stateMachine.validateTransition(TripStatus.PAUSING, TripStatus.PAUSED).isSuccess)
        assertTrue(stateMachine.validateTransition(TripStatus.PAUSED, TripStatus.RESUMING).isSuccess)
        assertTrue(stateMachine.validateTransition(TripStatus.RESUMING, TripStatus.RUNNING).isSuccess)
        assertTrue(stateMachine.validateTransition(TripStatus.RUNNING, TripStatus.STOPPING).isSuccess)
        assertTrue(stateMachine.validateTransition(TripStatus.PAUSED, TripStatus.STOPPING).isSuccess)
        assertTrue(stateMachine.validateTransition(TripStatus.STOPPING, TripStatus.STOPPED).isSuccess)

        assertTrue(stateMachine.validateTransition(null, TripStatus.RUNNING).isFailure)
        assertTrue(stateMachine.validateTransition(TripStatus.RUNNING, TripStatus.RESUMING).isFailure)
        assertTrue(stateMachine.validateTransition(TripStatus.STOPPED, TripStatus.RUNNING).isFailure)
    }
}
