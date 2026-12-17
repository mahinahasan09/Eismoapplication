package com.example.eismoapplication.data.auth

import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class FirebaseAuthRepository(
    private val firebaseAuth: FirebaseAuth,
    appScope: CoroutineScope,
    private val onBeforeSignOut: suspend () -> Unit = {}
) : AuthRepository {

    private val _accountCreatedNotice = MutableStateFlow(false)
    override val accountCreatedNotice: StateFlow<Boolean> = _accountCreatedNotice.asStateFlow()

    override val authState: StateFlow<AuthState> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser.toAuthState())
        }
        firebaseAuth.addAuthStateListener(listener)
        trySend(firebaseAuth.currentUser.toAuthState())
        awaitClose { firebaseAuth.removeAuthStateListener(listener) }
    }.stateIn(
        scope = appScope,
        started = SharingStarted.Eagerly,
        initialValue = firebaseAuth.currentUser.toAuthState()
    )

    override fun isSignedIn(): Boolean = firebaseAuth.currentUser != null

    override fun consumeAccountCreatedNotice(): Boolean =
        _accountCreatedNotice.compareAndSet(expect = true, update = false)

    override suspend fun signIn(email: String, password: String): AuthActionResult {
        _accountCreatedNotice.value = false
        val trimmedEmail = email.trim()
        val result = firebaseAuth.signInWithEmailAndPassword(trimmedEmail, password).awaitResult()
        return if (result.isSuccess) {
            AuthActionResult.Success
        } else {
            AuthActionResult.Failure(mapSignInException(result.exceptionOrNull()))
        }
    }

    override suspend fun register(email: String, password: String): AuthActionResult {
        _accountCreatedNotice.value = false
        val trimmedEmail = email.trim()
        val result = firebaseAuth.createUserWithEmailAndPassword(trimmedEmail, password).awaitResult()
        return if (result.isSuccess) {
            _accountCreatedNotice.value = true
            AuthActionResult.Success
        } else {
            AuthActionResult.Failure(mapRegisterException(result.exceptionOrNull()))
        }
    }

    override suspend fun sendPasswordReset(email: String): AuthActionResult {
        val trimmedEmail = email.trim()
        val result = firebaseAuth.sendPasswordResetEmail(trimmedEmail).awaitResult()
        if (result.isSuccess) {
            return AuthActionResult.Success
        }
        val mapped = mapResetException(result.exceptionOrNull())
        return if (mapped == null) {
            // Treat unregistered-email failures identically to success to prevent account enumeration.
            AuthActionResult.Success
        } else {
            AuthActionResult.Failure(mapped)
        }
    }

    override suspend fun signOut() {
        _accountCreatedNotice.value = false
        onBeforeSignOut()
        firebaseAuth.signOut()
    }

    internal enum class FirebaseErrorKind {
        NETWORK,
        TOO_MANY_REQUESTS,
        WEAK_PASSWORD,
        INVALID_USER,
        USER_COLLISION,
        INVALID_EMAIL,
        INVALID_CREDENTIALS,
        OTHER
    }

    internal companion object {
        fun classifyException(throwable: Throwable?): FirebaseErrorKind = when (throwable) {
            is FirebaseNetworkException -> FirebaseErrorKind.NETWORK
            is FirebaseTooManyRequestsException -> FirebaseErrorKind.TOO_MANY_REQUESTS
            is FirebaseAuthWeakPasswordException -> FirebaseErrorKind.WEAK_PASSWORD
            is FirebaseAuthInvalidUserException -> FirebaseErrorKind.INVALID_USER
            is com.google.firebase.auth.FirebaseAuthUserCollisionException -> FirebaseErrorKind.USER_COLLISION
            is FirebaseAuthInvalidCredentialsException -> {
                if (throwable.errorCode == "ERROR_INVALID_EMAIL") {
                    FirebaseErrorKind.INVALID_EMAIL
                } else {
                    FirebaseErrorKind.INVALID_CREDENTIALS
                }
            }
            else -> FirebaseErrorKind.OTHER
        }

        fun mapSignInException(throwable: Throwable?): AuthError =
            mapSignInKind(classifyException(throwable))

        fun mapSignInKind(kind: FirebaseErrorKind): AuthError = when (kind) {
            FirebaseErrorKind.NETWORK -> AuthError.NETWORK_UNAVAILABLE
            FirebaseErrorKind.TOO_MANY_REQUESTS -> AuthError.TOO_MANY_REQUESTS
            else -> AuthError.INVALID_CREDENTIALS
        }

        fun mapRegisterException(throwable: Throwable?): AuthError =
            mapRegisterKind(classifyException(throwable))

        fun mapRegisterKind(kind: FirebaseErrorKind): AuthError = when (kind) {
            FirebaseErrorKind.NETWORK -> AuthError.NETWORK_UNAVAILABLE
            FirebaseErrorKind.WEAK_PASSWORD -> AuthError.WEAK_PASSWORD
            FirebaseErrorKind.TOO_MANY_REQUESTS -> AuthError.TOO_MANY_REQUESTS
            FirebaseErrorKind.INVALID_EMAIL -> AuthError.INVALID_EMAIL_FORMAT
            FirebaseErrorKind.USER_COLLISION,
            FirebaseErrorKind.INVALID_USER,
            FirebaseErrorKind.INVALID_CREDENTIALS,
            FirebaseErrorKind.OTHER -> AuthError.REGISTRATION_GENERIC
        }

        fun mapResetException(throwable: Throwable?): AuthError? =
            mapResetKind(classifyException(throwable))

        fun mapResetKind(kind: FirebaseErrorKind): AuthError? = when (kind) {
            FirebaseErrorKind.NETWORK -> AuthError.NETWORK_UNAVAILABLE
            FirebaseErrorKind.TOO_MANY_REQUESTS -> AuthError.TOO_MANY_REQUESTS
            FirebaseErrorKind.INVALID_USER -> null
            FirebaseErrorKind.INVALID_EMAIL -> AuthError.INVALID_EMAIL_FORMAT
            else -> AuthError.RESET_GENERIC
        }
    }
}

private fun FirebaseUser?.toAuthState(): AuthState =
    if (this == null) {
        AuthState.SignedOut
    } else {
        AuthState.SignedIn(uid = uid, email = email)
    }

private suspend fun <T> Task<T>.awaitResult(): Result<T> =
    suspendCancellableCoroutine { continuation ->
        addOnCompleteListener { task ->
            if (!continuation.isActive) return@addOnCompleteListener
            if (task.isSuccessful) {
                @Suppress("UNCHECKED_CAST")
                continuation.resume(Result.success(task.result as T))
            } else {
                continuation.resume(
                    Result.failure(task.exception ?: IllegalStateException("Firebase task failed"))
                )
            }
        }
    }
