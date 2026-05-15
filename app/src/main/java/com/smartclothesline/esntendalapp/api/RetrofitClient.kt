package com.smartclothesline.esntendalapp.api

import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    private const val BASE_URL = "https://estendal.smartclothesline.org/"

    private val gson = GsonBuilder()
        .setLenient()
        .create()

    private val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    // AQUI ESTÁ A MAGIA DO TOKEN!
    private val httpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val original = chain.request()
            val requestBuilder = original.newBuilder()

            val token = TokenManager.getToken()

            // Só adiciona o token se ele existir E a rota NÃO for o login nem o registo
            if (!token.isNullOrEmpty() && !original.url.encodedPath.contains("login") && !original.url.encodedPath.contains("registar")) {
                requestBuilder.header("Authorization", "Token $token")
            }

            chain.proceed(requestBuilder.build())
        }
        .addInterceptor(logging)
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