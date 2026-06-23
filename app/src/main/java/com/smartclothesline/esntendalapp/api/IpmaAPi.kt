package com.smartclothesline.esntendalapp.api

import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path

data class IpmaResponse(
    val data: List<IpmaDayForecast>
)

data class IpmaDayForecast(
    val forecastDate: String,
    val tMax: String,
    val tMin: String,
    val idWeatherType: Int,
    val precipitaProb: String
)


interface IpmaApiService {
    @GET("open-data/forecast/meteorology/cities/daily/{globalIdLocal}.json")
    fun getForecast(@Path("globalIdLocal") locationId: Int): Call<IpmaResponse>
}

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