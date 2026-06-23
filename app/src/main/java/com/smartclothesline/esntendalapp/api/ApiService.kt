package com.smartclothesline.esntendalapp.api

import retrofit2.Call
import retrofit2.http.*

// --- MODELOS DE LOGIN E REGISTO ---
data class LoginRequest(
    val username: String,
    val password: String
)

data class LoginResponse(
    val token: String?,
    val username: String?,
    val email: String?,
    val non_field_errors: List<String>?
)

data class RegisterRequest(
    val username: String,
    val email: String,
    val password1: String,
    val password2: String
)
data class RegisterResponse(
    val ok: Boolean,
    val message: String?,
    val token: String?,
    val errors: Map<String, String>?
)

// --- MODELO DO DASHBOARD ---

data class DashboardResponse(
    val ok: Boolean,
    val has_device: Boolean,
    val device_id: Int?,
    val serial_number: String?,
    val username: String?,
    val email: String?,
    val device_name: String?,
    val is_open: Boolean,
    val lista_estendais: List<EstendalResumo>?,
    val sensors: SensorsData?,
    val location: String?
)
data class MobileDashboardResponse(
    val estendal_atual: RackInfo?,
    val sensor: SensorInfo?,
    val lista_estendais: List<RackSummary>?
)

data class RackInfo(
    val id: Int,
    val nome: String,
    val estado: String,
    val serial: String
)
data class SensorInfo(
    val temperatura: String,
    val humidade: String,
    val chuva: Boolean,
    val data_leitura: String
)
data class RackSummary(
    val id: Int,
    val nome: String
)

data class EstendalResumo(
    val id: Int,
    val nome: String
)

// === CLASSE DE SENSORES ===
data class SensorsData(
    val temp: String?,
    val hum: String?,
    val rain: String?,
    val light: String?,
    val secagem: String?,
    val altitude: String?,
    val pressao: String?
)

// --- MODELOS DO CONTROLE ---

data class ControlRequest(
    val serial_number: String,
    val action: String,
    val fabric_type: String = "misto",
    val item_count: Int = 1
)

data class ControlResponse(
    val ok: Boolean,
    val state: String?,
    val error: String?
)

// --- MODELOS DO PERFIL ---

data class UserProfileResponse(
    val ok: Boolean,
    val username: String,
    val email: String,
    val first_name: String?,
    val last_name: String?,
    val phone_number: String?
)

data class UserProfileUpdateRequest(
    val old_username: String,
    val username: String,
    val email: String,
    val first_name: String,
    val last_name: String,
    val phone_number: String,
    val password: String?
)

// --- MODELOS DO PAIRING ---

data class PairDeviceRequest(
    val serial_number: String,
    val pairing_code: String,
    val name: String,
    val location: String = "Casa",
    val username: String
)


data class GenericResponse(
    val ok: Boolean,
    val message: String?,
    val error: String?
)

// --- MODELOS DO RENAME DEVICE ---

data class RenameDeviceRequest(
    val nome_antigo: String,
    val novo_nome: String
)

data class RemoveDeviceRequest(
    val nome_estendal: String
)

// --- MODELOS DO HISTÓRICO ---
data class HistoryResponse(
    val ok: Boolean,
    val has_device: Boolean,
    val history: ChartData?,
    val events: List<EventData>?
)

data class ChartData(
    val temp: List<Float>,
    val hum: List<Float>
)

data class EventData(
    val time: String,
    val type: String,
    val desc: String,
    val raw_type: String
)

data class InviteRequest(
    val nome_estendal: String,
    val email: String
)

// --- MODELOS DOS CONVIDADOS ---

data class GuestUser(
    val id: Int,
    val username: String,
    val email: String,
    val role: String // "owner" ou "member"
)

data class GetGuestsResponse(
    val ok: Boolean,
    val guests: List<GuestUser>?,
    val error: String?
)

data class RemoveGuestRequest(
    val nome_estendal: String,
    val user_id: Int
)

// --- A TUA INTERFACE DE ROTAS ---
interface ApiService {
    @POST("api/login/")
    fun login(@Body request: LoginRequest): Call<LoginResponse>

    @POST("api/registar/")
    fun register(@Body request: RegisterRequest): Call<RegisterResponse>

    @GET("api/mobile/dashboard/")
    fun getMobileDashboard(@Query("id") rackId: Int? = null): Call<MobileDashboardResponse>

    @GET("api/device/state/")
    fun getDeviceState(
        @Query("username") user: String,
        @Query("rack_id") rackId: Int? = null
    ): Call<DashboardResponse>

    @POST("api/device/mobile-control/")
    fun controlDevice(@Body request: ControlRequest): Call<ControlResponse>

    @GET("api/user/profile/")
    fun getUserProfile(@Query("username") user: String): Call<UserProfileResponse>

    @POST("api/user/profile/update/")
    fun updateUserProfile(@Body request: UserProfileUpdateRequest): Call<GenericResponse>

    @POST("api/device/rename/")
    fun renameDevice(@Body request: RenameDeviceRequest): Call<GenericResponse>

    @POST("api/device/remove/")
    fun removeDevice(@Body request: RemoveDeviceRequest): Call<GenericResponse>

    @GET("api/device/history/")
    fun getDeviceHistory(
        @Query("username") user: String,
        @Query("rack_id") rackId: Int? = null): Call<HistoryResponse>

    @POST("api/pair/")
    fun pairDevice(@Body request: PairDeviceRequest): Call<GenericResponse>

    @POST("api/device/invite/")
    fun inviteGuest(@Body request: InviteRequest): Call<GenericResponse>

    @GET("api/device/guests/")
    fun getGuests(@Query("nome_estendal") nome_estendal: String): Call<GetGuestsResponse>

    @POST("api/device/remove_guest/")
    fun removeGuest(@Body request: RemoveGuestRequest): Call<GenericResponse>
    @POST("api/device/leave/")
    fun leaveRack(@Body request: RemoveDeviceRequest): Call<GenericResponse>
}