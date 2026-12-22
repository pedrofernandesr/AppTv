package com.pedro.cinetv.data.api

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TmdbClientLoggingTest {

    private fun buildMockClient(
        loggingInterceptor: HttpLoggingInterceptor,
        authInterceptor: okhttp3.Interceptor
    ): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .addInterceptor(authInterceptor)
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("{}".toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()
    }

    @Test
    fun debugLoggingRedactsApiKeyOnRequestAndResponse() {
        val secretKey = "SECRET_API_KEY_98765"
        val logs = mutableListOf<String>()

        val client = buildMockClient(
            loggingInterceptor = TmdbClient.createLoggingInterceptor(
                isDebug = true,
                level = HttpLoggingInterceptor.Level.BASIC,
                sink = logs::add
            ),
            authInterceptor = TmdbClient.createAuthInterceptor(readToken = "", apiKey = secretKey)
        )

        client.newCall(Request.Builder().url("https://api.themoviedb.org/3/trending/all/week").build()).execute().close()

        assertTrue("Expected at least one log line", logs.isNotEmpty())
        assertTrue("Secret api_key leaked into logs: $logs", logs.none { it.contains(secretKey) })
        assertTrue("Expected redacted api_key marker in response log: $logs", logs.any { it.contains("api_key=REDACTED") })
    }

    @Test
    fun debugLoggingRedactsApiKeyEvenIfAddedBeforeLoggingInterceptor() {
        val secretKey = "INLINE_KEY_55555"
        val logs = mutableListOf<String>()

        val client = buildMockClient(
            loggingInterceptor = TmdbClient.createLoggingInterceptor(
                isDebug = true,
                level = HttpLoggingInterceptor.Level.BASIC,
                sink = logs::add
            ),
            authInterceptor = TmdbClient.createAuthInterceptor(readToken = "", apiKey = "")
        )

        client.newCall(
            Request.Builder().url("https://api.themoviedb.org/3/movie/popular?language=pt-BR&api_key=$secretKey").build()
        ).execute().close()

        assertTrue(logs.isNotEmpty())
        assertTrue("Secret api_key leaked into logs: $logs", logs.none { it.contains(secretKey) })
        assertTrue(logs.any { it.contains("api_key=REDACTED") })
    }

    @Test
    fun debugLoggingRedactsBearerToken() {
        val secretToken = "SECRET_BEARER_TOKEN_123"
        val logs = mutableListOf<String>()

        val client = buildMockClient(
            loggingInterceptor = TmdbClient.createLoggingInterceptor(
                isDebug = true,
                level = HttpLoggingInterceptor.Level.HEADERS,
                sink = logs::add
            ),
            authInterceptor = TmdbClient.createAuthInterceptor(readToken = secretToken, apiKey = "")
        )

        client.newCall(Request.Builder().url("https://api.themoviedb.org/3/movie/popular").build()).execute().close()

        assertTrue(logs.isNotEmpty())
        assertTrue("Secret bearer token leaked into logs: $logs", logs.none { it.contains(secretToken) })
    }

    @Test
    fun releaseLoggingUsesNoneAndEmitsNothing() {
        val logs = mutableListOf<String>()
        val interceptor = TmdbClient.createLoggingInterceptor(
            isDebug = false,
            level = HttpLoggingInterceptor.Level.BASIC,
            sink = logs::add
        )

        assertEquals(HttpLoggingInterceptor.Level.NONE, interceptor.level)

        val client = buildMockClient(
            loggingInterceptor = interceptor,
            authInterceptor = TmdbClient.createAuthInterceptor(readToken = "", apiKey = "SECRET_RELEASE_KEY")
        )

        client.newCall(Request.Builder().url("https://api.themoviedb.org/3/movie/popular").build()).execute().close()
        assertFalse(logs.isNotEmpty())
    }
}
