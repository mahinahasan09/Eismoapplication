package com.example.eismoapplication.data.auth

import com.example.eismoapplication.data.auth.FirebaseAuthRepository.FirebaseErrorKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FirebaseAuthErrorMappingTest {

    @Test
    fun `sign in hides user-not-found and wrong-password behind same generic error`() {
        assertEquals(
            AuthError.INVALID_CREDENTIALS,
            FirebaseAuthRepository.mapSignInKind(FirebaseErrorKind.INVALID_USER)
        )
        assertEquals(
            AuthError.INVALID_CREDENTIALS,
            FirebaseAuthRepository.mapSignInKind(FirebaseErrorKind.INVALID_CREDENTIALS)
        )
        assertEquals(
            AuthError.NETWORK_UNAVAILABLE,
            FirebaseAuthRepository.mapSignInKind(FirebaseErrorKind.NETWORK)
        )
    }

    @Test
    fun `register hides email collision behind generic error while exposing weak password and network`() {
        assertEquals(
            AuthError.REGISTRATION_GENERIC,
            FirebaseAuthRepository.mapRegisterKind(FirebaseErrorKind.USER_COLLISION)
        )
        assertEquals(
            AuthError.WEAK_PASSWORD,
            FirebaseAuthRepository.mapRegisterKind(FirebaseErrorKind.WEAK_PASSWORD)
        )
        assertEquals(
            AuthError.NETWORK_UNAVAILABLE,
            FirebaseAuthRepository.mapRegisterKind(FirebaseErrorKind.NETWORK)
        )
        assertEquals(
            AuthError.INVALID_EMAIL_FORMAT,
            FirebaseAuthRepository.mapRegisterKind(FirebaseErrorKind.INVALID_EMAIL)
        )
    }

    @Test
    fun `password reset maps unregistered email to null so UI shows generic sent message`() {
        assertNull(FirebaseAuthRepository.mapResetKind(FirebaseErrorKind.INVALID_USER))
        assertEquals(
            AuthError.NETWORK_UNAVAILABLE,
            FirebaseAuthRepository.mapResetKind(FirebaseErrorKind.NETWORK)
        )
        assertEquals(
            AuthError.TOO_MANY_REQUESTS,
            FirebaseAuthRepository.mapResetKind(FirebaseErrorKind.TOO_MANY_REQUESTS)
        )
    }
}
