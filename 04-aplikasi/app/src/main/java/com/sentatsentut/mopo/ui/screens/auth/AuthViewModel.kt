package com.sentatsentut.mopo.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sentatsentut.mopo.data.repository.AuthActionResult
import com.sentatsentut.mopo.data.repository.AuthRepository
import com.sentatsentut.mopo.data.repository.UserRepository
import com.sentatsentut.mopo.domain.model.AppLanguage
import com.sentatsentut.mopo.domain.model.BackendSyncStatus
import com.sentatsentut.mopo.domain.model.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    LOGIN,
    REGISTER
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val username: String = "",
    val displayName: String = "",
    val email: String = "",
    val password: String = "",
    val passwordVisible: Boolean = false,
    val isSubmitting: Boolean = false,
    val validationError: ValidationError? = null,
    val backendStatus: BackendSyncStatus = BackendSyncStatus.OFFLINE_LOCAL
)

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _form = MutableStateFlow(AuthUiState())

    val uiState: StateFlow<AuthUiState> = combine(
        _form,
        authRepository.backendStatus
    ) { form, status ->
        form.copy(backendStatus = status)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AuthUiState()
    )

    init {
        viewModelScope.launch {
            authRepository.checkBackendHealth()
        }
    }

    fun selectMode(mode: AuthMode) {
        _form.update { it.copy(mode = mode, validationError = null) }
    }

    fun onUsernameChanged(value: String) {
        _form.update { it.copy(username = value.take(30), validationError = null) }
    }

    fun onDisplayNameChanged(value: String) {
        _form.update { it.copy(displayName = value.take(30), validationError = null) }
    }

    fun onEmailChanged(value: String) {
        _form.update { it.copy(email = value.take(100), validationError = null) }
    }

    fun onPasswordChanged(value: String) {
        _form.update { it.copy(password = value.take(72), validationError = null) }
    }

    fun togglePasswordVisibility() {
        _form.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            userRepository.setLanguage(language)
        }
    }

    fun submit(onAuthenticated: (onboardingCompleted: Boolean) -> Unit) {
        val current = _form.value
        if (current.isSubmitting) return

        viewModelScope.launch {
            _form.update { it.copy(isSubmitting = true, validationError = null) }
            val result = when (current.mode) {
                AuthMode.LOGIN -> authRepository.login(current.username, current.password)
                AuthMode.REGISTER -> authRepository.register(
                    rawUsername = current.username,
                    password = current.password,
                    rawDisplayName = current.displayName,
                    rawEmail = current.email
                )
            }
            when (result) {
                is AuthActionResult.Success -> {
                    _form.update { it.copy(isSubmitting = false, password = "", validationError = null) }
                    onAuthenticated(result.onboardingCompleted)
                }
                is AuthActionResult.Failure -> {
                    _form.update { it.copy(isSubmitting = false, validationError = result.error) }
                }
            }
        }
    }

    class Factory(
        private val authRepository: AuthRepository,
        private val userRepository: UserRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(authRepository, userRepository) as T
        }
    }
}
