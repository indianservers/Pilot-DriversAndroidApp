package com.indianservers.busdriver.ui.login

data class LoginUiState(
    val schoolCode: String = "",
    val username: String = "",
    val password: String = "",
    val appVersion: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val isLoggedIn: Boolean = false
) {
    val canLogin: Boolean
        get() = !isLoading &&
            schoolCode.isNotBlank() &&
            username.isNotBlank() &&
            password.isNotBlank()
}
