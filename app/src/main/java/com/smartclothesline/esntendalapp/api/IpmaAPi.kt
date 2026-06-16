package com.smartclothesline.esntendalapp.api

import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path

// 1. O Modelo de Dados que o IPMA devolve
data class IpmaResponse(
    val data: List<IpmaDayForecast>
)

data class IpmaDayForecast(
    val forecastDate: String, // Ex: "2026-06-13"
    val tMax: String,         // Temperatura Máxima
    val tMin: String,         // Temperatura Mínima
    val idWeatherType: Int,   // O código do sol, chuva, nuvens...
    val precipitaProb: String // Probabilidade de chuva
)

// 2. A Interface do Retrofit
interface IpmaApiService {
    @GET("open-data/forecast/meteorology/cities/daily/{globalIdLocal}.json")
    fun getForecast(@Path("globalIdLocal") locationId: Int): Call<IpmaResponse>
}

// 3. O Cliente Retrofit isolado só para o IPMA
object IpmaClient {
    private const val BASE_URL = "https://api.ipma.pt/"

    val instance: IpmaApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(IpmaApiService::class.java)
    }
}