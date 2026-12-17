package com.example.eismoapplication.data.remote

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

object EismoApiFactory {
    const val BASE_URL = "https://eismoinfo.lt/"

    val networkJson: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    fun createOkHttpClient(isUserSignedIn: () -> Boolean): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(AuthGuardInterceptor(isUserSignedIn))
            .addInterceptor(Utf8JsonInterceptor())
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

    fun createService(
        okHttpClient: OkHttpClient,
        baseUrl: String = BASE_URL
    ): EismoApiService {
        val contentType = "application/json; charset=utf-8".toMediaType()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(networkJson.asConverterFactory(contentType))
            .build()
            .create(EismoApiService::class.java)
    }
}
