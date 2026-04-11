package com.smartclothesline.esntendalapp.api

import retrofit2.Call
import retrofit2.http.*
import com.google.gson.annotations.SerializedName
import okhttp3.ResponseBody

// Modelos de dados para o Login
data class LoginRequest(
    @SerializedName("username") val email: String,
    @SerializedName("password") val password: String
)
data class LoginResponse(val ok: Boolean, val error: String?)

// Modelos para os Sensores
data class SensorData(
    val temperature: Float,
    val humidity: Float,
    val light_level: Int,
    val rain: Boolean
)

interface ApiService {
    @POST("login/")
    fun login(@Body request: LoginRequest): Call<LoginResponse>

    @GET("api/device/state/")
    fun getDeviceState(@Query("serial_number") serial: String): Call<Map<String, Any>>

    // Podes adicionar aqui os outros conforme precisarmos
}