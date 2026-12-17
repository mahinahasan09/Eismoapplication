package com.example.eismoapplication.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.eismoapplication.R
import com.example.eismoapplication.data.auth.AuthActionResult
import com.example.eismoapplication.data.auth.AuthError
import com.example.eismoapplication.data.auth.AuthRepository
import com.example.eismoapplication.ui.common.UiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    SIGN_IN,
    REGISTER,
    RESET_PASSWORD
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.SIGN_IN,
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isPasswordVisible: Boolean = false,
    val isConfirmPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: UiText? = null,
    val infoMessage: UiText? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onModeChange(mode: AuthMode) {
        _uiState.update {
            it.copy(
                mode = mode,
                password = if (mode == AuthMode.RESET_PASSWORD) "" else it.password,
                confirmPassword = "",
                isPasswordVisible = false,
                isConfirmPasswordVisible = false,
                errorMessage = null,
                infoMessage = null
            )
        }
    }

    fun onEmailChange(email: String) {
        _uiState.update { it.copy(email = email, errorMessage = null, infoMessage = null) }
    }

    fun onPasswordChange(password: String) {
        _uiState.update { it.copy(password = password, errorMessage = null, infoMessage = null) }
    }

    fun onConfirmPasswordChange(confirmPassword: String) {
        _uiState.update {
            it.copy(confirmPassword = confirmPassword, errorMessage = null, infoMessage = null)
        }
    }

    fun onTogglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun onToggleConfirmPasswordVisibility() {
        _uiState.update { it.copy(isConfirmPasswordVisible = !it.isConfirmPasswordVisible) }
    }

    fun submit() {
        val state = _uiState.value
        if (state.isLoading) return

        val validationError = validate(state)
        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError, infoMessage = null) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            val result = when (state.mode) {
                AuthMode.SIGN_IN -> authRepository.signIn(state.email, state.password)
                AuthMode.REGISTER -> authRepository.register(state.email, state.password)
                AuthMode.RESET_PASSWORD -> authRepository.sendPasswordReset(state.email)
            }
            when (result) {
                is AuthActionResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            infoMessage = if (state.mode == AuthMode.RESET_PASSWORD) {
                                UiText.StringResource(R.string.auth_reset_sent_generic)
                            } else {
                                null
                            }
                        )
                    }
                }
                is AuthActionResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.error.toUiText()
                        )
                    }
                }
            }
        }
    }

    private fun validate(state: AuthUiState): UiText? {
        val trimmedEmail = state.email.trim()
        if (trimmedEmail.isEmpty()) {
            return UiText.StringResource(R.string.auth_error_empty_email)
        }
        if (!EMAIL_REGEX.matches(trimmedEmail)) {
            return UiText.StringResource(R.string.auth_error_invalid_email_format)
        }
        if (state.mode == AuthMode.RESET_PASSWORD) {
            return null
        }
        if (state.password.isEmpty()) {
            return UiText.StringResource(R.string.auth_error_empty_password)
        }
        if (state.mode == AuthMode.REGISTER) {
            if (state.password.length < MIN_PASSWORD_LENGTH) {
                return UiText.StringResource(R.string.auth_error_weak_password)
            }
            if (state.password != state.confirmPassword) {
                return UiText.StringResource(R.string.auth_error_passwords_do_not_match)
            }
        }
        return null
    }

    private fun AuthError.toUiText(): UiText = when (this) {
        AuthError.INVALID_CREDENTIALS -> UiText.StringResource(R.string.auth_error_invalid_credentials)
        AuthError.WEAK_PASSWORD -> UiText.StringResource(R.string.auth_error_weak_password)
        AuthError.INVALID_EMAIL_FORMAT -> UiText.StringResource(R.string.auth_error_invalid_email_format)
        AuthError.REGISTRATION_GENERIC -> UiText.StringResource(R.string.auth_error_registration_generic)
        AuthError.NETWORK_UNAVAILABLE -> UiText.StringResource(R.string.auth_error_network)
        AuthError.TOO_MANY_REQUESTS -> UiText.StringResource(R.string.auth_error_too_many_requests)
        AuthError.RESET_GENERIC -> UiText.StringResource(R.string.auth_error_reset_generic)
    }

    companion object {
        private const val MIN_PASSWORD_LENGTH = 6
        private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

        fun factory(authRepository: AuthRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AuthViewModel(authRepository) as T
                }
            }
    }
}
