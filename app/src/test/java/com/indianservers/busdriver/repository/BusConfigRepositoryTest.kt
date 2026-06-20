package com.indianservers.busdriver.repository

import org.junit.Ignore
import org.junit.Test

@Ignore("Phase 10 scaffold: requires fake BusConfigApiService and in-memory Room DAO wiring.")
class BusConfigRepositoryTest {
    @Test fun serverSuccessCachesConfig() = Unit
    @Test fun serverUnavailableReturnsCachedConfig() = Unit
    @Test fun invalidServerTrackingConfigIgnored() = Unit
}
