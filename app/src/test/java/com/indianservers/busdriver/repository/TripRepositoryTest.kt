package com.indianservers.busdriver.repository

import org.junit.Ignore
import org.junit.Test

@Ignore("Phase 10 scaffold: requires fake TripApiService, session, location, and broadcast repositories.")
class TripRepositoryTest {
    @Test fun startTripSavesServerTripId() = Unit
    @Test fun missingTripIdFails() = Unit
    @Test fun pauseDisablesBroadcasting() = Unit
    @Test fun stopDisablesBroadcastingAndStopsTracking() = Unit
    @Test fun cannotStartSecondActiveTrip() = Unit
}
