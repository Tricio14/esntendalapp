package com.smartclothesline.esntendalapp.ui.screens

import androidx.compose.foundation.Image
import com.smartclothesline.esntendalapp.R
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.util.Log
import com.smartclothesline.esntendalapp.api.*
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import okhttp3.ResponseBody

@Composable
fun LoginScreen(onNavigateToRegister: () -> Unit = {},
                onNavigateToForgotPassword: () -> Unit = {},
                onNavigateToDashboard: () -> Unit = {}) {
    val coroutineScope = rememberCoroutineScope()

    // Estados
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPwd by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }

    // Definição exata de cores do teu código React
    val colorPrimaryDark = Color(0xFF1A5B93)
    val colorCyan = Color(0xFF00C2E0)
    val colorTextSecondary = Color(0xFF7AAFC8)
    val colorTextMuted = Color(0xFF94B8CC)

    // Fundo principal com gradiente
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
        // Decoração da "onda" no topo
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(RoundedCornerShape(bottomStartPercent = 60, bottomEndPercent = 60))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0x1F00C2E0), // rgba(0,194,224,0.12) aprox
                            Color(0x0F1A5B93)  // rgba(26,91,147,0.06) aprox
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // --- ÁREA DO LOGÓTIPO ---
            Box(
                modifier = Modifier
                    .size(180.dp)
                    .shadow(
                        elevation = 16.dp,
                        shape = RoundedCornerShape(16.dp),
                        spotColor = Color(0x4D00C2E0)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo), // SEM o .png
                    contentDescription = "Logotipo Estendal Inteligente",
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    contentScale = ContentScale.Fit
                )
            }

            /*Text(
                text = "Secagem Conectada & Eficiente".uppercase(),
                fontSize = 13.sp,
                color = Color(0xFF5B9AB8),
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
            )*/

            // --- CARTÃO DE LOGIN ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .background(
                        color = Color(0xD1FFFFFF),
                        shape = RoundedCornerShape(32.dp)
                    )
                    .border(
                        width = 1.dp,
                        color = Color(0x2E00C2E0),
                        shape = RoundedCornerShape(32.dp)
                    )
                    .padding(horizontal = 24.dp, vertical = 28.dp)
            ) {
                Column {
                    Text(
                        text = "Bem-vindo de volta \uD83D\uDC4B",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colorPrimaryDark,
                        letterSpacing = (-0.3).sp
                    )

                    Text(
                        text = "Entre na sua conta para continuar",
                        fontSize = 13.sp,
                        color = colorTextSecondary,
                        modifier = Modifier.padding(top = 5.dp, bottom = 26.dp)
                    )

                    // Campo: E-MAIL
                    Text(
                        text = "E-MAIL",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorPrimaryDark,
                        letterSpacing = 0.7.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    CustomTextField(
                        value = email,
                        onValueChange = { email = it },
                        placeholder = "seu@email.com",
                        icon = Icons.Default.Email,
                        iconColor = colorCyan
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Campo: SENHA
                    Text(
                        text = "SENHA",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorPrimaryDark,
                        letterSpacing = 0.7.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    CustomTextField(
                        value = password,
                        onValueChange = { password = it },
                        placeholder = "••••••••",
                        icon = Icons.Default.Lock,
                        iconColor = colorCyan,
                        isPassword = true,
                        showPassword = showPwd,
                        onTogglePassword = { showPwd = !showPwd }
                    )

                    // Link: Esqueceu a senha?
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        Text(
                            text = "Esqueceu a senha?",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colorCyan,
                            modifier = Modifier
                                .padding(top = 8.dp, bottom = 24.dp)
                                .clickable { onNavigateToForgotPassword() }
                        )
                    }

                    // Botão: Entrar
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
                                    // Aqui podias mostrar um Toast ou mudar um estado de erro
                                    return@clickable
                                }

                                loading = true

                                // Criamos o pedido
                                val loginRequest = LoginRequest(email = email, password = password)

                                // Chamamos o Retrofit
                                RetrofitClient.instance.login(loginRequest).enqueue(object : Callback<ResponseBody> {
                                    override fun onResponse(call: Call<ResponseBody>, response: Response<ResponseBody>) {
                                        loading = false
                                        if (response.isSuccessful) {
                                            // Lemos o texto bruto que o Django enviou
                                            val textoDoDjango = response.body()?.string()
                                            Log.d("API_TEST", "Resposta BRUTA do Servidor: $textoDoDjango")

                                            // Podes fazer o onNavigateToDashboard() aqui temporariamente só para avançar
                                        } else {
                                            Log.e("API_TEST", "Erro ${response.code()}: ${response.errorBody()?.string()}")
                                        }
                                    }

                                    override fun onFailure(call: Call<ResponseBody>, t: Throwable) {
                                        loading = false
                                        Log.e("API_TEST", "Erro Crítico: ${t.message}")
                                    }
                                })
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (loading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Entrar", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    // Divisor
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 20.dp)
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0x2600C2E0))
                        Text("ou", fontSize = 12.sp, color = colorTextMuted, modifier = Modifier.padding(horizontal = 12.dp))
                        HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0x2600C2E0))
                    }

                    // Botão Google
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xB3FFFFFF))
                            .border(1.5.dp, Color(0x3300C2E0), RoundedCornerShape(16.dp))
                            .clickable { /* Ação Google */ },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("G ", color = colorPrimaryDark, fontWeight = FontWeight.ExtraBold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Continuar com Google", color = colorPrimaryDark, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    // Bottom Text (O ERRO ESTAVA AQUI, AGORA ESTÁ CORRIGIDO)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 20.dp),
                        horizontalArrangement = Arrangement.Center // <--- A correção foi esta!
                    ) {
                        Text("Não tem conta? ", fontSize = 14.sp, color = colorTextMuted)
                        Text(
                            text = "Criar Conta",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorCyan,
                            modifier = Modifier.clickable { onNavigateToRegister() }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

// Componente auxiliar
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
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(placeholder, color = Color(0xFF1A5B93).copy(alpha = 0.5f), fontSize = 15.sp)
                    }
                    innerTextField()
                }
                if (isPassword) {
                    IconButton(onClick = onTogglePassword, modifier = Modifier.size(32.dp)) {
                        // A correção do ícone foi esta: usar um emoji enquanto não instalamos os ícones completos!
                        Text(text = if (showPassword) "🙈" else "👁", fontSize = 16.sp)
                    }
                }
            }
        }
    )
}