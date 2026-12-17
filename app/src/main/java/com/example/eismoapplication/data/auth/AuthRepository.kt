package com.example.eismoapplication.data.auth

import kotlinx.coroutines.flow.StateFlow

sealed interface AuthState {
    data object SignedOut : AuthState
    data class SignedIn(
        val uid: String,
        val email: String?
    ) : AuthState
}

enum class AuthError {
    INVALID_CREDENTIALS,
    WEAK_PASSWORD,
    INVALID_EMAIL_FORMAT,
    REGISTRATION_GENERIC,
    NETWORK_UNAVAILABLE,
    TOO_MANY_REQUESTS,
    RESET_GENERIC
}

sealed interface AuthActionResult {
    data object Success : AuthActionResult
    data class Failure(val error: AuthError) : AuthActionResult
}

interface AuthRepository {
    val authState: StateFlow<AuthState>
    val accountCreatedNotice: StateFlow<Boolean>
    fun isSignedIn(): Boolean
    fun consumeAccountCreatedNotice(): Boolean
    suspend fun signIn(email: String, password: String): AuthActionResult
    suspend fun register(email: String, password: String): AuthActionResult
    suspend fun sendPasswordReset(email: String): AuthActionResult
    suspend fun signOut()
}
