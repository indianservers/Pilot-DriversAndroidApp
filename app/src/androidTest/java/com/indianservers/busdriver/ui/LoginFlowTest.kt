package com.indianservers.busdriver.ui

import org.junit.Ignore
import org.junit.Test

@Ignore("Phase 10 scaffold: requires fake session/auth injection for deterministic UI flow.")
class LoginFlowTest {
    @Test fun loginScreenAppearsWhenNoSession() = Unit
    @Test fun emptyFieldsDisableLogin() = Unit
    @Test fun settingsCanOpenBeforeLogin() = Unit
    @Test fun mockSuccessfulLoginNavigatesDashboard() = Unit
}
