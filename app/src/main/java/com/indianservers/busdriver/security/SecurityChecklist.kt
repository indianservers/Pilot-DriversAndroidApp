package com.indianservers.busdriver.security

import com.indianservers.busdriver.BuildConfig

object SecurityChecklist {
    fun releaseFindings(apiBaseUrl: String): List<String> {
        val findings = mutableListOf<String>()
        findings += "TLS validation is not disabled by the app."
        findings += "Auth headers are attached by the authenticated interceptor."
        findings += "Verbose logging enabled: ${BuildConfig.ENABLE_VERBOSE_LOGGING}."
        findings += "Mock location allowed: ${BuildConfig.ALLOW_MOCK_LOCATION}."
        if (apiBaseUrl.startsWith("http://")) {
            findings += "PARTIAL: HTTP API URL configured. Use HTTPS for production."
        }
        findings += "PARTIAL: token storage still uses DataStore placeholder; migrate to Android Keystore before broad production rollout."
        return findings
    }
}
