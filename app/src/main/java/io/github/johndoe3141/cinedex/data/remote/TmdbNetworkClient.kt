package io.github.johndoe3141.cinedex.data.remote

import io.github.johndoe3141.cinedex.data.TmdbConfig
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Configures OkHttp (HTTP transport + optional Bearer token auth) and Retrofit clients for TMDB v3 & v4.
 */
object TmdbNetworkClient {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    /**
     * In direct dev mode, attaches the app-level Read Access Token automatically unless a
     * v4 endpoint already supplied a user-level Authorization header.
     *
     * In Cloudflare Proxy mode (TmdbConfig.isUsingProxy == true), no app-level token is sent
     * from the phone — the Cloudflare Worker injects the secret token server-side!
     */
    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val requestBuilder = original.newBuilder()
            .header("Accept", "application/json")

        if (original.header("Authorization") == null &&
            !TmdbConfig.isUsingProxy &&
            TmdbConfig.readAccessToken.isNotBlank()
        ) {
            requestBuilder.header("Authorization", "Bearer ${TmdbConfig.readAccessToken}")
        }

        chain.proceed(requestBuilder.build())
    }

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val converterFactory = json.asConverterFactory("application/json".toMediaType())

    val apiService: TmdbApiService by lazy {
        Retrofit.Builder()
            .baseUrl(TmdbConfig.v3BaseUrl)
            .client(okHttpClient)
            .addConverterFactory(converterFactory)
            .build()
            .create(TmdbApiService::class.java)
    }

    val v4ApiService: TmdbV4ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(TmdbConfig.v4BaseUrl)
            .client(okHttpClient)
            .addConverterFactory(converterFactory)
            .build()
            .create(TmdbV4ApiService::class.java)
    }
}
