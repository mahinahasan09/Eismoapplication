package com.example.eismoapplication.data.remote

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

/**
 * Ensures JSON responses are decoded as UTF-8 even if a server or intermediary omits charset.
 */
class Utf8JsonInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        val body = response.body ?: return response
        val contentType = body.contentType()
        val charset = contentType?.charset()
        if (charset != null && charset.name().equals("UTF-8", ignoreCase = true)) {
            return response
        }
        val bytes = body.bytes()
        return response.newBuilder()
            .body(bytes.toResponseBody(UTF8_JSON_MEDIA_TYPE))
            .build()
    }

    private companion object {
        val UTF8_JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
