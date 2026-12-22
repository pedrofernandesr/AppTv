package com.pedro.cinetv.data.api

import com.pedro.cinetv.BuildConfig
import com.pedro.cinetv.util.AppLog
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object TmdbClient {
    private const val BASE_URL = "https://api.themoviedb.org/3/"
    private val API_KEY_REGEX = Regex("""([?&]api_key=)[^&\s]+""", RegexOption.IGNORE_CASE)
    private val BEARER_REGEX = Regex("""(Bearer\s+)\S+""", RegexOption.IGNORE_CASE)

    internal fun sanitizeLogMessage(message: String): String =
        message
            .replace(API_KEY_REGEX, "$1REDACTED")
            .replace(BEARER_REGEX, "$1REDACTED")

    internal fun createAuthInterceptor(
        readToken: String = BuildConfig.TMDB_READ_ACCESS_TOKEN,
        apiKey: String = BuildConfig.TMDB_API_KEY
    ): Interceptor = Interceptor { chain ->
        val original = chain.request()
        val requestBuilder = original.newBuilder()

        if (readToken.isNotBlank()) {
            requestBuilder.header("Authorization", "Bearer $readToken")
        } else if (apiKey.isNotBlank()) {
            val url = original.url.newBuilder()
                .addQueryParameter("api_key", apiKey)
                .build()
            requestBuilder.url(url)
        }

        requestBuilder.header("Accept", "application/json")
        chain.proceed(requestBuilder.build())
    }

    internal fun createLoggingInterceptor(
        isDebug: Boolean = BuildConfig.DEBUG,
        level: HttpLoggingInterceptor.Level = HttpLoggingInterceptor.Level.BASIC,
        sink: (String) -> Unit = { AppLog.d("TmdbClient", it) }
    ): HttpLoggingInterceptor = HttpLoggingInterceptor { raw ->
        sink(sanitizeLogMessage(raw))
    }.apply {
        redactHeader("Authorization")
        this.level = if (isDebug) level else HttpLoggingInterceptor.Level.NONE
    }

    val api: TmdbApi by lazy {
        val client = OkHttpClient.Builder()
            .addInterceptor(createLoggingInterceptor())
            .addInterceptor(createAuthInterceptor())
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TmdbApi::class.java)
    }
}
