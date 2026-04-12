package com.smartclothesline.esntendalapp.ui.screens

import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.gson.Gson
import com.smartclothesline.esntendalapp.R
import com.smartclothesline.esntendalapp.api.*
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

@Composable
fun LoginScreen(
    onNavigateToRegister: () -> Unit = {},
    onNavigateToDashboard: (String) -> Unit = {}
) {
    val context = LocalContext.current

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPwd by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val colorPrimaryDark = Color(0xFF1A5B93)
    val colorCyan = Color(0xFF00C2E0)
    val colorTextSecondary = Color(0xFF7AAFC8)
    val colorTextMuted = Color(0xFF94B8CC)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to Color(0xFFE0F7FD),
                    0.35f to Color(0xFFF0FBFF),
                    1.0f to Color(0xFFF5FDFF)
                )
            )
    ) {
        // Onda no topo
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(RoundedCornerShape(bottomStartPercent = 60, bottomEndPercent = 60))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0x1F00C2E0),
                            Color(0x0F1A5B93)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 24.dp), // Ajustado para dar espaço em cima
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // --- ÁREA DO LOGÓTIPO ---
            Image(
                painter = painterResource(id = R.drawable.logo),
                contentDescription = "Logotipo Estendal Inteligente",
                modifier = Modifier
                    .size(300.dp)
                    .padding(bottom = 0.dp),
                contentScale = ContentScale.Fit
            )

            // --- CARTÃO DE LOGIN ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-24).dp)
                    .padding(horizontal = 16.dp)
                    .background(Color(0xD1FFFFFF), RoundedCornerShape(32.dp))
                    .border(1.dp, Color(0x2E00C2E0), RoundedCornerShape(32.dp))
                    .padding(horizontal = 24.dp, vertical = 28.dp)
            ) {
                Column {
                    Text("Bem-vindo de volta \uD83D\uDC4B", fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = colorPrimaryDark, letterSpacing = (-0.3).sp)
                    Text("Entre na sua conta para continuar", fontSize = 13.sp, color = colorTextSecondary, modifier = Modifier.padding(top = 5.dp, bottom = 26.dp))

                    Text("E-MAIL", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colorPrimaryDark, letterSpacing = 0.7.sp, modifier = Modifier.padding(bottom = 8.dp))
                    CustomTextField(value = email, onValueChange = { email = it }, placeholder = "seu@email.com", icon = Icons.Default.Email, iconColor = colorCyan)
                    Spacer(modifier = Modifier.height(16.dp))

                    Text("SENHA", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colorPrimaryDark, letterSpacing = 0.7.sp, modifier = Modifier.padding(bottom = 8.dp))
                    CustomTextField(value = password, onValueChange = { password = it }, placeholder = "••••••••", icon = Icons.Default.Lock, iconColor = colorCyan, isPassword = true, showPassword = showPwd, onTogglePassword = { showPwd = !showPwd })

                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        Text(
                            text = "Esqueceu a senha?",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colorCyan,
                            modifier = Modifier
                                .padding(top = 8.dp, bottom = 24.dp)
                                .clickable {
                                    val url = "https://estendal.smartclothesline.org/password_reset/?from_app=true"
                                    val customTabsIntent = CustomTabsIntent.Builder().setShowTitle(true).build()
                                    customTabsIntent.launchUrl(context, Uri.parse(url))
                                }
                        )
                    }

                    if (errorMessage != null) {
                        Text(text = errorMessage!!, color = Color.Red, fontSize = 13.sp, modifier = Modifier.padding(bottom = 16.dp))
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (loading) Brush.linearGradient(listOf(Color(0xFF7ADDE8), Color(0xFF5FC8D4)))
                                else Brush.linearGradient(listOf(Color(0xFF00C2E0), Color(0xFF0099B8), Color(0xFF1A5B93)))
                            )
                            .clickable(enabled = !loading) {
                                if (email.isBlank() || password.isBlank()) {
                                    errorMessage = "Preencha todos os campos."
                                    return@clickable
                                }

                                loading = true
                                errorMessage = null

                                val loginRequest = LoginRequest(email = email.trim(), password = password.trim())

                                RetrofitClient.instance.login(loginRequest).enqueue(object : Callback<LoginResponse> {
                                    override fun onResponse(call: Call<LoginResponse>, response: Response<LoginResponse>) {
                                        loading = false
                                        if (response.isSuccessful && response.body()?.ok == true) {
                                            onNavigateToDashboard(email)
                                        } else {
                                            try {
                                                val erroRaw = response.errorBody()?.string()
                                                val errorObj = Gson().fromJson(erroRaw, LoginResponse::class.java)
                                                errorMessage = errorObj.error ?: "E-mail ou senha incorretos."
                                            } catch (e: Exception) {
                                                errorMessage = "Erro ao validar os dados."
                                            }
                                        }
                                    }

                                    override fun onFailure(call: Call<LoginResponse>, t: Throwable) {
                                        loading = false
                                        errorMessage = "Erro de rede. Verifica a tua ligação."
                                    }
                                })
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (loading) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Text("Entrar", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    }

                    // Botão do Google foi removido!

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 24.dp), // Subiu para preencher o espaço do Google
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text("Não tem conta? ", fontSize = 14.sp, color = colorTextMuted)
                        Text("Criar Conta", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colorCyan, modifier = Modifier.clickable { onNavigateToRegister() })
                    }
                }
            }
        }
    }
}

@Composable
fun CustomTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: ImageVector,
    iconColor: Color,
    isPassword: Boolean = false,
    showPassword: Boolean = false,
    onTogglePassword: () -> Unit = {}
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF1A5B93)),
        keyboardOptions = KeyboardOptions(keyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Email),
        visualTransformation = if (isPassword && !showPassword) PasswordVisualTransformation() else VisualTransformation.None,
        cursorBrush = SolidColor(Color(0xFF00C2E0)),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .background(Color(0xCCF0FBFF), RoundedCornerShape(16.dp))
                    .border(1.5.dp, Color(0x3300C2E0), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(placeholder, color = Color(0xFF1A5B93).copy(alpha = 0.5f), fontSize = 15.sp)
                    innerTextField()
                }
                if (isPassword) {
                    IconButton(onClick = onTogglePassword, modifier = Modifier.size(32.dp)) {
                        Text(text = if (showPassword) "🙈" else "👁", fontSize = 16.sp)
                    }
                }
            }
        }
    )
}