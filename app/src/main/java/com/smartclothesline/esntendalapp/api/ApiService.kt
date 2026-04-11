package com.smartclothesline.esntendalapp.api

import com.google.gson.annotations.SerializedName
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

// --- Modelos de dados para o Login ---
data class LoginRequest(
    @SerializedName("username") val email: String,
    @SerializedName("password") val password: String
)

data class LoginResponse(val ok: Boolean, val error: String?)


// --- Modelos de dados para o Registo ---
data class RegisterRequest(
    val username: String,
    val email: String,
    @SerializedName("password1") val passwordOne: String,
    @SerializedName("password2") val passwordTwo: String
)

data class RegisterResponse(
    val ok: Boolean,
    val message: String?,
    val errors: Map<String, String>?
)


// --- Modelos para os Sensores ---
data class SensorData(
    val temperature: Float,
    val humidity: Float,
    val light_level: Int,
    val rain: Boolean
)


// --- Interface principal do Retrofit ---
interface ApiService {

    @POST("login/")
    fun login(@Body request: LoginRequest): Call<LoginResponse>

    @POST("registo/")
    fun register(@Body request: RegisterRequest): Call<RegisterResponse>

    @GET("api/device/state/")
    fun getDeviceState(@Query("serial_number") serial: String): Call<Map<String, Any>>

}