package com.smartclothesline.esntendalapp.api

import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    private const val BASE_URL = "https://estendal.smartclothesline.org/"

    // 1. Criar o GSON leniente uma única vez
    private val gson = GsonBuilder()
        .setLenient()
        .create()

    // 2. Configurar o log para vermos tudo o que entra e sai no Logcat
    private val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val httpClient = OkHttpClient.Builder()
        .addInterceptor(logging)
        .build()

    // 3. Criar a instância única (Singleton) de forma limpa
    val instance: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create(gson)) // Usa o GSON leniente aqui!
            .client(httpClient)
            .build()
            .create(ApiService::class.java)
    }
}