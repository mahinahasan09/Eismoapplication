package com.example.eismoapplication.data.remote

import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test

class AuthGuardInterceptorTest {

    private lateinit var mockWebServer: MockWebServer

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
    }

    @Test
    fun `blocks request before reaching network when user is signed out`() {
        val client = EismoApiFactory.createOkHttpClient(isUserSignedIn = { false })
        val request = Request.Builder()
            .url(mockWebServer.url("/weather-conditions-service"))
            .build()

        assertThrows(UnauthenticatedRequestException::class.java) {
            client.newCall(request).execute()
        }
        assertEquals(0, mockWebServer.requestCount)
    }

    @Test
    fun `strips Firebase or auth headers and decodes UTF-8 Lithuanian characters when signed in`() = runTest {
        val lithuanianJson = """
            [
              {
                "id": "1",
                "irenginys": "Šeduva A9",
                "pavadinimas": "Panevėžys–Šiauliai",
                "kelio_danga": "Pažliugęs sniegas",
                "lat": "55.75",
                "lng": "23.75"
              }
            ]
        """.trimIndent()
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                // Omit charset intentionally to verify UTF-8 decoding fallback.
                .setHeader("Content-Type", "application/json")
                .setBody(lithuanianJson)
        )

        val baseClient: OkHttpClient = EismoApiFactory.createOkHttpClient(isUserSignedIn = { true })
            .newBuilder()
            .addInterceptor { chain ->
                val polluted = chain.request().newBuilder()
                    .header("Authorization", "Bearer secret-firebase-token")
                    .header("Cookie", "session=secret")
                    .header("X-Firebase-Token", "secret")
                    .build()
                chain.proceed(polluted)
            }
            .build()

        // Ensure AuthGuardInterceptor runs after any upstream header addition in tests as well:
        val guardedClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val polluted = chain.request().newBuilder()
                    .header("Authorization", "Bearer secret-firebase-token")
                    .header("Cookie", "session=secret")
                    .header("X-Firebase-Token", "secret")
                    .build()
                chain.proceed(polluted)
            }
            .addInterceptor(AuthGuardInterceptor { true })
            .addInterceptor(Utf8JsonInterceptor())
            .build()

        val service = EismoApiFactory.createService(
            okHttpClient = guardedClient,
            baseUrl = mockWebServer.url("/").toString()
        )
        val result = StationMapper.mapValidStations(service.getWeatherConditions())

        val recorded = mockWebServer.takeRequest()
        assertNull(recorded.getHeader("Authorization"))
        assertNull(recorded.getHeader("Cookie"))
        assertNull(recorded.getHeader("X-Firebase-Token"))

        assertEquals(1, result.size)
        assertEquals("Šeduva A9", result.single().stationName)
        assertEquals("Panevėžys–Šiauliai", result.single().roadName)
        assertEquals("Pažliugęs sniegas", result.single().roadSurfaceRaw)
        // Also avoid unused warning
        assertEquals(0, baseClient.interceptors.indexOfFirst { it is AuthGuardInterceptor })
    }
}
