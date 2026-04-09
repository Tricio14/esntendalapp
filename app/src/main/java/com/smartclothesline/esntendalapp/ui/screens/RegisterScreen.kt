package com.smartclothesline.esntendalapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun RegisterScreen(onNavigateToLogin: () -> Unit = {}) {
    val coroutineScope = rememberCoroutineScope()

    // Estados para os campos de texto
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    // Estados para as passwords
    var showPwd by remember { mutableStateOf(false) }
    var showConfirmPwd by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }

    // A nossa paleta de cores oficial do Estendal Inteligente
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
        // Onda decorativa no topo
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp) // Um pouco mais curta para caber o formulário de registo que é maior
                .clip(RoundedCornerShape(bottomStartPercent = 60, bottomEndPercent = 60))
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0x1F00C2E0), Color(0x0F1A5B93))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // --- LOGOTIPO COMPACTO ---
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .shadow(elevation = 12.dp, shape = RoundedCornerShape(16.dp), spotColor = Color(0x4D00C2E0)),
                contentAlignment = Alignment.Center
            ) {
                Text("LOGO", color = colorPrimaryDark, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(24.dp))

            // --- CARTÃO DE REGISTO ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .background(color = Color(0xD1FFFFFF), shape = RoundedCornerShape(32.dp))
                    .border(width = 1.dp, color = Color(0x2E00C2E0), shape = RoundedCornerShape(32.dp))
                    .padding(horizontal = 24.dp, vertical = 28.dp)
            ) {
                Column {
                    Text(
                        text = "Criar Conta \uD83D\uDE80", // Emoji Foguete
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colorPrimaryDark,
                        letterSpacing = (-0.3).sp
                    )

                    Text(
                        text = "Junta-te a nós e automatiza o teu estendal",
                        fontSize = 13.sp,
                        color = colorTextSecondary,
                        modifier = Modifier.padding(top = 5.dp, bottom = 24.dp)
                    )

                    // Campo: NOME
                    Text("NOME", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colorPrimaryDark, modifier = Modifier.padding(bottom = 6.dp))
                    CustomTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = "O teu nome",
                        icon = Icons.Default.Person,
                        iconColor = colorCyan
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Campo: E-MAIL
                    Text("E-MAIL", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colorPrimaryDark, modifier = Modifier.padding(bottom = 6.dp))
                    CustomTextField(
                        value = email,
                        onValueChange = { email = it },
                        placeholder = "seu@email.com",
                        icon = Icons.Default.Email,
                        iconColor = colorCyan
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Campo: SENHA
                    Text("SENHA", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colorPrimaryDark, modifier = Modifier.padding(bottom = 6.dp))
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

                    Spacer(modifier = Modifier.height(14.dp))

                    // Campo: CONFIRMAR SENHA
                    Text("CONFIRMAR SENHA", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colorPrimaryDark, modifier = Modifier.padding(bottom = 6.dp))
                    CustomTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        placeholder = "••••••••",
                        icon = Icons.Default.Lock,
                        iconColor = colorCyan,
                        isPassword = true,
                        showPassword = showConfirmPwd,
                        onTogglePassword = { showConfirmPwd = !showConfirmPwd }
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    // Botão: Registar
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
                                loading = true
                                coroutineScope.launch {
                                    delay(1200) // Simula o tempo de ligar ao Django
                                    loading = false
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (loading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Registar", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    // Bottom Text
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text("Já tens conta? ", fontSize = 14.sp, color = colorTextMuted)
                        Text(
                            text = "Entrar",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorCyan,
                            modifier = Modifier.clickable { onNavigateToLogin() }
                        )
                    }
                }
            }
        }
    }
}