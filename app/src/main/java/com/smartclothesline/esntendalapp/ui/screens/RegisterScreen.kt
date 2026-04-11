package com.smartclothesline.esntendalapp.ui.screens

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.gson.Gson
import com.smartclothesline.esntendalapp.api.*
import kotlinx.coroutines.delay
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

@Composable
fun RegisterScreen(
    onNavigateToLogin: () -> Unit = {}
) {
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    var showPwd by remember { mutableStateOf(false) }
    var showConfirmPwd by remember { mutableStateOf(false) }

    var loading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    // --- LÓGICA DE VALIDAÇÃO EM TEMPO REAL ---
    val isLengthValid = password.length >= 8
    val hasUpper = password.any { it.isUpperCase() }
    val hasLower = password.any { it.isLowerCase() }
    val hasNumber = password.any { it.isDigit() }
    val isNotUsername = username.isNotBlank() && !password.contains(username, ignoreCase = true)
    val passwordsMatch = password.isNotEmpty() && password == confirmPassword

    // O botão só fica ativo se TUDO estiver correto e os campos preenchidos
    val isFormValid = isLengthValid && hasUpper && hasLower && hasNumber &&
            isNotUsername && passwordsMatch &&
            email.isNotBlank() && username.isNotBlank()

    // Navegação Automática após sucesso
    LaunchedEffect(successMessage) {
        if (successMessage != null) {
            delay(2000)
            onNavigateToLogin()
        }
    }

    val colorPrimaryDark = Color(0xFF1A5B93)
    val colorCyan = Color(0xFF00C2E0)
    val colorTextSecondary = Color(0xFF7AAFC8)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to Color(0xFFE0F7FD),
                    1.0f to Color(0xFFF5FDFF)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = 48.dp, bottom = 32.dp), // Ajustado para caber melhor no ecrã
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .background(Color(0xD1FFFFFF), RoundedCornerShape(32.dp))
                    .border(1.dp, Color(0x2E00C2E0), RoundedCornerShape(32.dp))
                    .padding(horizontal = 24.dp, vertical = 28.dp)
            ) {
                Column {
                    Text("Criar Conta", fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = colorPrimaryDark)
                    Text("Junte-se a nós para começar", fontSize = 13.sp, color = colorTextSecondary, modifier = Modifier.padding(top = 5.dp, bottom = 24.dp))

                    // --- NOME DE UTILIZADOR ---
                    Text("NOME DE UTILIZADOR", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colorPrimaryDark, modifier = Modifier.padding(bottom = 8.dp))
                    CustomTextField(value = username, onValueChange = { username = it }, placeholder = "Seu nome", icon = Icons.Default.Person, iconColor = colorCyan)
                    Spacer(modifier = Modifier.height(16.dp))

                    // --- E-MAIL ---
                    Text("E-MAIL", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colorPrimaryDark, modifier = Modifier.padding(bottom = 8.dp))
                    CustomTextField(value = email, onValueChange = { email = it }, placeholder = "seu@email.com", icon = Icons.Default.Email, iconColor = colorCyan)
                    Spacer(modifier = Modifier.height(16.dp))

                    // --- PASSWORD ---
                    Text("SENHA", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colorPrimaryDark, modifier = Modifier.padding(bottom = 8.dp))
                    CustomTextField(value = password, onValueChange = { password = it }, placeholder = "••••••••", icon = Icons.Default.Lock, iconColor = colorCyan, isPassword = true, showPassword = showPwd, onTogglePassword = { showPwd = !showPwd })

                    // CHECKLIST DE REGRAS (Visível mal o utilizador comece a escrever)
                    Column(modifier = Modifier.padding(top = 8.dp, start = 4.dp)) {
                        PasswordRequirement("Pelo menos 8 caracteres", isLengthValid)
                        PasswordRequirement("Pelo menos 1 letra maiúscula", hasUpper)
                        PasswordRequirement("Pelo menos 1 letra minúscula", hasLower)
                        PasswordRequirement("Pelo menos 1 número", hasNumber)
                        PasswordRequirement("Diferente do nome de utilizador", isNotUsername && password.isNotEmpty())
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    // --- CONFIRMAR PASSWORD ---
                    Text("CONFIRMAR SENHA", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colorPrimaryDark, modifier = Modifier.padding(bottom = 8.dp))
                    CustomTextField(value = confirmPassword, onValueChange = { confirmPassword = it }, placeholder = "Repetir password", icon = Icons.Default.Lock, iconColor = colorCyan, isPassword = true, showPassword = showConfirmPwd, onTogglePassword = { showConfirmPwd = !showConfirmPwd })

                    // Regra final das passwords coincidirem
                    Column(modifier = Modifier.padding(top = 8.dp, start = 4.dp)) {
                        PasswordRequirement("As passwords devem coincidir", passwordsMatch)
                    }
                    Spacer(modifier = Modifier.height(24.dp))

                    // --- MENSAGENS DO SERVIDOR ---
                    if (errorMessage != null) {
                        Text(text = errorMessage!!, color = Color.Red, fontSize = 13.sp, modifier = Modifier.padding(bottom = 16.dp))
                    }
                    if (successMessage != null) {
                        Text(text = successMessage!!, color = Color(0xFF00A86B), fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 16.dp))
                    }

                    // --- BOTÃO INTELIGENTE ---
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(18.dp))
                            // Se estiver válido, fica azul/ciano. Se não, fica cinzento bloqueado!
                            .background(
                                if (isFormValid && !loading) Brush.linearGradient(listOf(Color(0xFF00C2E0), Color(0xFF1A5B93)))
                                else Brush.linearGradient(listOf(Color(0xFFB0BEC5), Color(0xFF90A4AE)))
                            )
                            .clickable(enabled = isFormValid && !loading) {
                                loading = true
                                errorMessage = null
                                successMessage = null

                                val request = RegisterRequest(username.trim(), email.trim(), password.trim(), confirmPassword.trim())

                                RetrofitClient.instance.register(request).enqueue(object : Callback<RegisterResponse> {
                                    override fun onResponse(call: Call<RegisterResponse>, response: Response<RegisterResponse>) {
                                        loading = false
                                        if (response.isSuccessful && response.body()?.ok == true) {
                                            successMessage = "Conta criada com sucesso! A redirecionar..."
                                        } else {
                                            try {
                                                val errorString = response.errorBody()?.string()
                                                val errorObj = Gson().fromJson(errorString, RegisterResponse::class.java)
                                                errorMessage = errorObj.errors?.values?.firstOrNull() ?: "Erro ao criar conta."
                                            } catch (e: Exception) {
                                                errorMessage = "Erro ao processar resposta do servidor."
                                            }
                                        }
                                    }

                                    override fun onFailure(call: Call<RegisterResponse>, t: Throwable) {
                                        loading = false
                                        errorMessage = "Erro de rede: Verifica a ligação."
                                    }
                                })
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (loading) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Text("Criar Conta", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    }

                    // --- VOLTAR AO LOGIN ---
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text("Já tem conta? ", fontSize = 14.sp, color = colorTextSecondary)
                        Text("Entrar", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colorCyan, modifier = Modifier.clickable { onNavigateToLogin() })
                    }
                }
            }
        }
    }
}

// Componente para desenhar cada linha da checklist de forma elegante
@Composable
fun PasswordRequirement(text: String, isValid: Boolean) {
    val color = if (isValid) Color(0xFF00A86B) else Color(0xFF94B8CC) // Verde se válido, cinzento claro se não
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            color = color,
            fontSize = 11.sp,
            fontWeight = if (isValid) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}