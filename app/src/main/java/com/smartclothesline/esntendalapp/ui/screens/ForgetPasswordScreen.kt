package com.smartclothesline.esntendalapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ForgotPasswordScreen(onNavigateToLogin: () -> Unit = {}) {
    val coroutineScope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var emailSent by remember { mutableStateOf(false) } // Para mostrar uma mensagem de sucesso

    // A nossa paleta de cores
    val colorPrimaryDark = Color(0xFF1A5B93)
    val colorCyan = Color(0xFF00C2E0)
    val colorTextSecondary = Color(0xFF7AAFC8)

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
                .height(260.dp)
                .clip(RoundedCornerShape(bottomStartPercent = 60, bottomEndPercent = 60))
                .background(Brush.linearGradient(colors = listOf(Color(0x1F00C2E0), Color(0x0F1A5B93))))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // --- LOGOTIPO COMPACTO ---
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .shadow(elevation = 12.dp, shape = RoundedCornerShape(16.dp), spotColor = Color(0x4D00C2E0)),
                contentAlignment = Alignment.Center
            ) {
                Text("LOGO", color = colorPrimaryDark, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(32.dp))

            // --- CARTÃO DE RECUPERAÇÃO ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .background(color = Color(0xD1FFFFFF), shape = RoundedCornerShape(32.dp))
                    .border(width = 1.dp, color = Color(0x2E00C2E0), shape = RoundedCornerShape(32.dp))
                    .padding(horizontal = 24.dp, vertical = 32.dp)
            ) {
                Column {
                    Text(
                        text = "Recuperar Senha \uD83D\uDD12", // Emoji Cadeado
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = colorPrimaryDark,
                        letterSpacing = (-0.3).sp
                    )

                    Text(
                        text = "Insere o teu e-mail e enviaremos um link para redefinires a tua senha.",
                        fontSize = 13.sp,
                        color = colorTextSecondary,
                        modifier = Modifier.padding(top = 8.dp, bottom = 28.dp),
                        lineHeight = 18.sp
                    )

                    if (emailSent) {
                        // Mensagem de sucesso verde
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFE8F5E9), RoundedCornerShape(12.dp))
                                .border(1.dp, Color(0xFF4CAF50), RoundedCornerShape(12.dp))
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "E-mail de recuperação enviado! Verifica a tua caixa de entrada.",
                                color = Color(0xFF2E7D32),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        // Campo: E-MAIL
                        Text("E-MAIL", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colorPrimaryDark, modifier = Modifier.padding(bottom = 6.dp))
                        CustomTextField(
                            value = email,
                            onValueChange = { email = it },
                            placeholder = "seu@email.com",
                            icon = Icons.Default.Email,
                            iconColor = colorCyan
                        )
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    // Botão: Enviar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (loading) Brush.linearGradient(listOf(Color(0xFF7ADDE8), Color(0xFF5FC8D4)))
                                else Brush.linearGradient(listOf(Color(0xFF00C2E0), Color(0xFF0099B8), Color(0xFF1A5B93)))
                            )
                            .clickable(enabled = !loading && !emailSent) {
                                loading = true
                                coroutineScope.launch {
                                    delay(1500) // Simula envio de e-mail ao backend
                                    loading = false
                                    emailSent = true
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (loading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Text(
                                if (emailSent) "Reenviar Link" else "Enviar Link",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    // Bottom Text para voltar
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Voltar ao Login",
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