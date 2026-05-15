package com.smartclothesline.esntendalapp.api

import retrofit2.Call
import retrofit2.http.*

// --- MODELOS DE LOGIN E REGISTO ---
data class LoginRequest(val username: String, val password: String)

// Devolvi o username e email para o teu LoginScreen.kt não dar erro!
data class LoginResponse(
    val token: String?,
    val username: String?,
    val email: String?,
    val non_field_errors: List<String>?
)

data class RegisterRequest(val username: String, val email: String, val password1: String, val password2: String)
data class RegisterResponse(val ok: Boolean, val message: String?, val token: String?, val errors: Map<String, String>?)

// --- MODELO DO DASHBOARD NOVO (Para o DashboardScreen) ---
data class MobileDashboardResponse(
    val estendal_atual: RackInfo?,
    val sensor: SensorInfo?,
    val lista_estendais: List<RackSummary>?
)

data class RackInfo(val id: Int, val nome: String, val estado: String, val serial: String)
data class SensorInfo(val temperatura: String, val humidade: String, val chuva: Boolean, val data_leitura: String)
data class RackSummary(val id: Int, val nome: String)

data class EstendalResumo(val id: Int, val nome: String)

// --- MODELOS ANTIGOS (Atualizados para suportar múltiplos estendais!) ---
data class DashboardResponse(
    val ok: Boolean,
    val has_device: Boolean,
    val device_id: Int?,
    val username: String?,
    val email: String?,
    val device_name: String?,
    val is_open: Boolean,
    val lista_estendais: List<EstendalResumo>?,
    val sensors: Map<String, String>?
)

// --- MODELOS DE CONTROLO HTTP ---
data class ControlRequest(
    val serial_number: String,
    val action: String,
    val hash: String
)

data class ControlResponse(
    val ok: Boolean,
    val state: String?,
    val error: String?
)

data class UserProfileResponse(
    val ok: Boolean,
    val username: String,
    val email: String,
    val first_name: String?,
    val last_name: String?,
    val phone_number: String?
)

// --- A TUA INTERFACE DE ROTAS ---
interface ApiService {
    @POST("api/login/")
    fun login(@Body request: LoginRequest): Call<LoginResponse>

    @POST("api/registar/")
    fun register(@Body request: RegisterRequest): Call<RegisterResponse>

    // O Endpoint Novo!
    @GET("api/mobile/dashboard/")
    fun getMobileDashboard(@Query("id") rackId: Int? = null): Call<MobileDashboardResponse>

    // O Endpoint Antigo (AGORA COM rack_id OPCIONAL!)
    @GET("api/device/state/")
    fun getDeviceState(
        @Query("username") user: String,
        @Query("rack_id") rackId: Int? = null // <--- Se mandarmos o ID, o Django devolve esse estendal!
    ): Call<DashboardResponse>

    @POST("api/control/")
    fun controlDevice(@Body request: ControlRequest): Call<ControlResponse>

    @GET("api/user/profile/")
    fun getUserProfile(@Query("username") user: String): Call<UserProfileResponse>
}