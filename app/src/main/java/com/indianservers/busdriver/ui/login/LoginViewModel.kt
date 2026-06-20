package com.indianservers.busdriver.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.indianservers.busdriver.data.remote.network.ApiResult
import com.indianservers.busdriver.domain.model.LoginCredentials
import com.indianservers.busdriver.domain.usecase.LoginUseCase
import com.indianservers.busdriver.utils.DeviceUtils
import com.indianservers.busdriver.utils.ValidationUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LoginViewModel(
    private val loginUseCase: LoginUseCase,
    deviceUtils: DeviceUtils
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        LoginUiState(appVersion = deviceUtils.getAppVersion())
    )
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onSchoolCodeChanged(value: String) {
        _uiState.update { it.copy(schoolCode = value, error = null, message = null) }
    }

    fun onUsernameChanged(value: String) {
        _uiState.update { it.copy(username = value, error = null, message = null) }
    }

    fun onPasswordChanged(value: String) {
        _uiState.update { it.copy(password = value, error = null, message = null) }
    }

    fun login() {
        viewModelScope.launch {
            val state = _uiState.value
            val credentials = ValidationUtils.validateLoginCredentials(
                schoolCode = state.schoolCode,
                username = state.username,
                password = state.password
            ).getOrElse { throwable ->
                _uiState.update {
                    it.copy(error = throwable.message ?: "Enter valid login details.")
                }
                return@launch
            }

            _uiState.update { it.copy(isLoading = true, error = null, message = null) }
            when (val result = loginUseCase(credentials)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            password = "",
                            isLoading = false,
                            isLoggedIn = true,
                            message = "Login successful.",
                            error = null
                        )
                    }
                }

                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isLoggedIn = false,
                            error = result.message,
                            message = null
                        )
                    }
                }

                ApiResult.Loading -> Unit
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(error = null, message = null) }
    }
}
