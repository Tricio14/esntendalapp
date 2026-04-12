package com.smartclothesline.esntendalapp.api

import retrofit2.Call
import retrofit2.http.*
import com.google.gson.annotations.SerializedName

// --- MODELOS DE LOGIN ---
data class LoginRequest(
    @SerializedName("username") val email: String,
    @SerializedName("password") val password: String
)
data class LoginResponse(val ok: Boolean, val error: String?)

// --- MODELOS DE REGISTO ---
data class RegisterRequest(val username: String, val email: String, val password1: String, val password2: String)
data class RegisterResponse(val ok: Boolean, val errors: Map<String, String>?)

// --- MODELO DO DASHBOARD ---
data class DashboardResponse(
    val ok: Boolean,
    val has_device: Boolean,
    val device_name: String?,
    val is_open: Boolean,
    val sensors: Map<String, String>?
)

// --- MODELOS DE CONTROLO (NOVOS) ---
data class ControlRequest(
    val serial_number: String,
    val action: String // Tem de ser "open" ou "close"
)

data class ControlResponse(
    val ok: Boolean,
    val state: String?
)

// --- A TUA INTERFACE DE ROTAS ---
interface ApiService {
    @POST("login/")
    fun login(@Body request: LoginRequest): Call<LoginResponse>

    @POST("registo/")
    fun register(@Body request: RegisterRequest): Call<RegisterResponse>

    // A rota que o Dashboard usa para pedir os dados
    @GET("api/device/state/")
    fun getDeviceState(@Query("username") user: String): Call<DashboardResponse>

    // A nova rota para enviar a ordem de abrir/fechar
    @POST("api/control/")
    fun controlDevice(@Body request: ControlRequest): Call<ControlResponse>
}