package com.indianservers.busdriver.repository

import org.junit.Ignore
import org.junit.Test

@Ignore("Phase 10 scaffold: requires fake SafetyApiService, session, trip, location, and safety DAO wiring.")
class SafetyRepositoryTest {
    @Test fun emergencyOnlineSends() = Unit
    @Test fun emergencyOfflineQueues() = Unit
    @Test fun otherWithoutMessageFails() = Unit
    @Test fun duplicateRapidEmergencyBlocked() = Unit
    @Test fun safetyEventIncludesTripAndLocationWhenAvailable() = Unit
}
