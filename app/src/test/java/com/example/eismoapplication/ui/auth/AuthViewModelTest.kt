package com.example.eismoapplication.ui.auth

import com.example.eismoapplication.R
import com.example.eismoapplication.data.auth.AuthActionResult
import com.example.eismoapplication.data.auth.AuthError
import com.example.eismoapplication.data.auth.AuthRepository
import com.example.eismoapplication.data.auth.AuthState
import com.example.eismoapplication.ui.common.UiText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `register with mismatched passwords shows validation error without calling repository`() = runTest {
        val repo = FakeAuthRepository()
        val viewModel = AuthViewModel(repo)

        viewModel.onModeChange(AuthMode.REGISTER)
        viewModel.onEmailChange("user@example.com")
        viewModel.onPasswordChange("secret123")
        viewModel.onConfirmPasswordChange("different123")
        viewModel.submit()

        assertEquals(
            UiText.StringResource(R.string.auth_error_passwords_do_not_match),
            viewModel.uiState.value.errorMessage
        )
        assertEquals(0, repo.registerCalls)
    }

    @Test
    fun `register with short password shows weak password error`() = runTest {
        val repo = FakeAuthRepository()
        val viewModel = AuthViewModel(repo)

        viewModel.onModeChange(AuthMode.REGISTER)
        viewModel.onEmailChange("user@example.com")
        viewModel.onPasswordChange("12345")
        viewModel.onConfirmPasswordChange("12345")
        viewModel.submit()

        assertEquals(
            UiText.StringResource(R.string.auth_error_weak_password),
            viewModel.uiState.value.errorMessage
        )
        assertEquals(0, repo.registerCalls)
    }

    @Test
    fun `reset password success shows generic sent message`() = runTest {
        val repo = FakeAuthRepository()
        val viewModel = AuthViewModel(repo)

        viewModel.onModeChange(AuthMode.RESET_PASSWORD)
        viewModel.onEmailChange("user@example.com")
        viewModel.submit()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.errorMessage)
        assertEquals(
            UiText.StringResource(R.string.auth_reset_sent_generic),
            viewModel.uiState.value.infoMessage
        )
        assertEquals(1, repo.resetCalls)
    }

    @Test
    fun `sign in failure maps network error to network string resource`() = runTest {
        val repo = FakeAuthRepository(
            signInResult = AuthActionResult.Failure(AuthError.NETWORK_UNAVAILABLE)
        )
        val viewModel = AuthViewModel(repo)

        viewModel.onEmailChange("user@example.com")
        viewModel.onPasswordChange("secret123")
        viewModel.submit()
        advanceUntilIdle()

        assertEquals(
            UiText.StringResource(R.string.auth_error_network),
            viewModel.uiState.value.errorMessage
        )
    }

    private class FakeAuthRepository(
        private val signInResult: AuthActionResult = AuthActionResult.Success,
        private val registerResult: AuthActionResult = AuthActionResult.Success,
        private val resetResult: AuthActionResult = AuthActionResult.Success
    ) : AuthRepository {
        private val _authState = MutableStateFlow<AuthState>(AuthState.SignedOut)
        override val authState: StateFlow<AuthState> = _authState
        private val _accountCreatedNotice = MutableStateFlow(false)
        override val accountCreatedNotice: StateFlow<Boolean> = _accountCreatedNotice

        var registerCalls = 0
        var resetCalls = 0

        override fun isSignedIn(): Boolean = _authState.value is AuthState.SignedIn
        override fun consumeAccountCreatedNotice(): Boolean = _accountCreatedNotice.compareAndSet(true, false)

        override suspend fun signIn(email: String, password: String): AuthActionResult = signInResult

        override suspend fun register(email: String, password: String): AuthActionResult {
            registerCalls++
            return registerResult
        }

        override suspend fun sendPasswordReset(email: String): AuthActionResult {
            resetCalls++
            return resetResult
        }

        override suspend fun signOut() {
            _authState.value = AuthState.SignedOut
        }
    }
}
