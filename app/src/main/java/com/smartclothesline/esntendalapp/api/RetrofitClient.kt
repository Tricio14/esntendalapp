package com.smartclothesline.esntendalapp.api

import android.util.Log
import com.google.gson.GsonBuilder
import com.smartclothesline.esntendalapp.BuildConfig
import com.smartclothesline.esntendalapp.utils.HttpLogPolicy
import com.smartclothesline.esntendalapp.utils.LogSanitizer
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    private const val BASE_URL = "https://estendal.smartclothesline.org/"

    private val gson = GsonBuilder()
        .setLenient()
        .create()

    /**
     * HTTP logging is only installed in debug builds, logs headers only (never
     * bodies, which contain passwords and tokens) and redacts sensitive headers.
     * Release builds get no logging interceptor at all.
     */
    private fun buildLoggingInterceptor(): HttpLoggingInterceptor? {
        if (HttpLogPolicy.levelFor(BuildConfig.DEBUG) == HttpLogPolicy.Level.NONE) return null
        val sanitizingLogger = object : HttpLoggingInterceptor.Logger {
            override fun log(message: String) {
                Log.d("HTTP", LogSanitizer.sanitize(message))
            }
        }
        return HttpLoggingInterceptor(sanitizingLogger).apply {
            level = HttpLoggingInterceptor.Level.HEADERS
            HttpLogPolicy.redactedHeaders.forEach { redactHeader(it) }
        }
    }

    private val httpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val original = chain.request()
            val requestBuilder = original.newBuilder()

            val token = TokenManager.getToken()


            if (!token.isNullOrEmpty() && !original.url.encodedPath.contains("login") && !original.url.encodedPath.contains("registar")) {
                requestBuilder.header("Authorization", "Token $token")
            }

            chain.proceed(requestBuilder.build())
        }
        .apply { buildLoggingInterceptor()?.let { addInterceptor(it) } }
        .build()

    val instance: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .client(httpClient)
            .build()
            .create(ApiService::class.java)
    }
}