package com.indianservers.busdriver.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.indianservers.busdriver.data.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.baseUrlFlow.collect { baseUrl ->
                _uiState.update { state ->
                    state.copy(
                        currentBaseUrl = baseUrl,
                        editableBaseUrl = state.editableBaseUrl.ifBlank { baseUrl }
                    )
                }
            }
        }
    }

    fun onUrlChanged(value: String) {
        _uiState.update {
            it.copy(
                editableBaseUrl = value,
                message = null,
                error = null
            )
        }
    }

    fun saveBaseUrl() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, message = null, error = null) }

            val result = settingsRepository.updateBaseUrl(_uiState.value.editableBaseUrl)
            result.fold(
                onSuccess = { savedUrl ->
                    _uiState.update {
                        it.copy(
                            currentBaseUrl = savedUrl,
                            editableBaseUrl = savedUrl,
                            isSaving = false,
                            message = "API base URL saved.",
                            error = null
                        )
                    }
                },
                onFailure = { throwable ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            message = null,
                            error = throwable.message ?: "Unable to save API base URL."
                        )
                    }
                }
            )
        }
    }

    fun resetBaseUrl() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, message = null, error = null) }

            val result = settingsRepository.resetBaseUrl()
            result.fold(
                onSuccess = { defaultUrl ->
                    _uiState.update {
                        it.copy(
                            currentBaseUrl = defaultUrl,
                            editableBaseUrl = defaultUrl,
                            isSaving = false,
                            message = "API base URL reset to default.",
                            error = null
                        )
                    }
                },
                onFailure = { throwable ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            message = null,
                            error = throwable.message ?: "Unable to reset API base URL."
                        )
                    }
                }
            )
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null, error = null) }
    }
}
