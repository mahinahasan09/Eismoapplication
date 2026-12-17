package com.example.eismoapplication.data.remote

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

class UnauthenticatedRequestException(
    message: String = "Authentication required before calling Eismo Info API"
) : IOException(message)

/**
 * Enforces authentication before any network call is sent and ensures no Firebase tokens
 * or user metadata are ever transmitted to eismoinfo.lt.
 */
class AuthGuardInterceptor(
    private val isUserSignedIn: () -> Boolean
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        if (!isUserSignedIn()) {
            throw UnauthenticatedRequestException()
        }
        val original = chain.request()
        val sanitized = original.newBuilder()
            .removeHeader("Authorization")
            .removeHeader("Cookie")
            .removeHeader("X-Firebase-AppCheck")
            .removeHeader("X-Firebase-Token")
            .header("Accept", "application/json")
            .build()
        return chain.proceed(sanitized)
    }
}
