@file:OptIn(ExperimentalMaterial3Api::class)

package com.smartclothesline.esntendalapp.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(
    hasDevice: Boolean, // <-- NOVA VARIÁVEL
    deviceName: String, // <-- NOVA VARIÁVEL
    onNavigateToHome: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToDeviceSettings: () -> Unit, // <-- NOVA AÇÃO PARA CLICAR NO ESTENDAL
    onLogout: () -> Unit
) {
    val colorPrimaryDark = Color(0xFF1A5B93)
    val colorCyan = Color(0xFF00C2E0)
    val colorBackground = Color(0xFFF0FBFF)

    var autoMode by remember { mutableStateOf(true) }
    var nightMode by remember { mutableStateOf(false) }
    var pushNotif by remember { mutableStateOf(true) }
    var emailNotif by remember { mutableStateOf(true) }
    var rainAlert by remember { mutableStateOf(true) }
    var windAlert by remember { mutableStateOf(false) }
    var tempAlert by remember { mutableStateOf(true) }

    Scaffold(
        topBar = { TopAppBar(title = { Column { Text("Definições", fontSize = 18.sp, fontWeight = FontWeight.Black, color = colorPrimaryDark); Text("Conta e preferências", fontSize = 12.sp, color = Color(0xFF7AAFC8)) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White.copy(alpha = 0.9f))) },
        bottomBar = { CustomBottomBar(currentTab = "settings", onHomeClick = onNavigateToHome, onHistoryClick = onNavigateToHistory) },
        containerColor = colorBackground
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Spacer(modifier = Modifier.height(16.dp))

            // --- PERFIL DO UTILIZADOR GENÉRICO (Até fazermos o ecrã de Login) ---
            Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp), modifier = Modifier.fillMaxWidth().border(1.dp, colorCyan.copy(alpha = 0.14f), RoundedCornerShape(20.dp))) {
                Box(modifier = Modifier.fillMaxWidth().height(4.dp).background(Brush.horizontalGradient(listOf(colorCyan, colorPrimaryDark))))
                Row(modifier = Modifier.fillMaxWidth().background(Color.White).padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(54.dp).background(Brush.linearGradient(listOf(colorCyan, colorPrimaryDark)), RoundedCornerShape(14.dp)).shadow(8.dp, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Text("U", fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color.White) }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Utilizador", fontSize = 16.sp, fontWeight = FontWeight.Black, color = colorPrimaryDark)
                        Text("A aguardar início de sessão", fontSize = 13.sp, color = Color(0xFF7AAFC8)) // Sem Premium!
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // --- APP INFO STRIP ---
            Row(modifier = Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.72f), RoundedCornerShape(20.dp)).border(1.dp, colorCyan.copy(alpha = 0.14f), RoundedCornerShape(20.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(36.dp).background(colorCyan.copy(alpha = 0.1f), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Checkroom, contentDescription = null, tint = colorCyan, modifier = Modifier.size(20.dp)) }
                Spacer(modifier = Modifier.width(14.dp))
                Column { Text("Estendal Inteligente", fontSize = 13.sp, fontWeight = FontWeight.Black, color = colorPrimaryDark); Text("Secagem Conectada & Eficiente · v3.1.0", fontSize = 11.sp, color = Color(0xFF7AAFC8)) }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // --- AUTOMAÇÃO E NOTIFICAÇÕES (Mantêm-se iguais) ---
            SectionTitle("Automação")
            SettingsCard {
                AppSettingRow(icon = Icons.Rounded.FlashOn, iconColor = colorCyan, title = "Modo Automático", subtitle = "Fecha ao detectar chuva") { CustomToggle(on = autoMode, onToggle = { autoMode = it }) }
                HorizontalDivider(color = colorCyan.copy(alpha = 0.08f))
                AppSettingRow(icon = Icons.Rounded.NightlightRound, iconColor = colorPrimaryDark, title = "Modo Nocturno", subtitle = "Fecha às 22:00") { CustomToggle(on = nightMode, onToggle = { nightMode = it }) }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // --- DISPOSITIVO E SUPORTE ---
            SectionTitle("Sistema")
            SettingsCard {
                // SE EXISTIR ESTENDAL, MOSTRA E PERMITE CLICAR
                if (hasDevice) {
                    AppSettingRow(
                        icon = Icons.Rounded.Wifi, iconColor = colorCyan, title = deviceName, subtitle = "Online · Firmware v2.4.1",
                        modifier = Modifier.clickable { onNavigateToDeviceSettings() } // <-- AGORA É CLICÁVEL!
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(8.dp).background(colorCyan, CircleShape))
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Rounded.ChevronRight, null, tint = Color(0xFFB0D0DE))
                        }
                    }
                    HorizontalDivider(color = colorCyan.copy(alpha = 0.08f))
                }

                // Suporte (Sem Segurança)
                AppSettingRow(icon = Icons.Rounded.HelpOutline, iconColor = Color(0xFF0099B8), title = "Suporte & Ajuda", subtitle = "FAQ e contacto") { Icon(Icons.Rounded.ChevronRight, null, tint = Color(0xFFB0D0DE)) }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // --- LOGOUT ---
            Button(onClick = onLogout, colors = ButtonDefaults.buttonColors(containerColor = colorCyan.copy(alpha = 0.04f)), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().height(56.dp).border(1.5.dp, Color(0xFF0099B8).copy(alpha = 0.2f), RoundedCornerShape(20.dp)), elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)) {
                Icon(Icons.Rounded.Logout, contentDescription = null, tint = Color(0xFF0099B8), modifier = Modifier.size(18.dp)); Spacer(modifier = Modifier.width(8.dp)); Text("Sair da Conta", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0099B8))
            }
            Text("Estendal Inteligente v3.1.0 · © 2026", fontSize = 11.sp, color = Color(0xFFB0D0DE), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp))
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun SectionTitle(text: String) { Text(text, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7AAFC8), modifier = Modifier.padding(bottom = 10.dp, start = 8.dp).fillMaxWidth()) }
@Composable
fun SettingsCard(content: @Composable ColumnScope.() -> Unit) { Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.82f)), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFF00C2E0).copy(alpha = 0.14f), RoundedCornerShape(24.dp)), content = content) }
@Composable
fun AppSettingRow(icon: ImageVector, iconColor: Color, title: String, subtitle: String, modifier: Modifier = Modifier, trailingContent: @Composable () -> Unit) { Row(modifier = Modifier.fillMaxWidth().then(modifier).padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) { Box(modifier = Modifier.size(36.dp).background(iconColor.copy(alpha = 0.09f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = iconColor, modifier = Modifier.size(16.dp)) }; Spacer(modifier = Modifier.width(16.dp)); Column(modifier = Modifier.weight(1f)) { Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A5B93)); Text(subtitle, fontSize = 12.sp, color = Color(0xFF7AAFC8), modifier = Modifier.padding(top = 2.dp)) }; trailingContent() } }
@Composable
fun CustomToggle(on: Boolean, onToggle: (Boolean) -> Unit) { val bgColor by animateColorAsState(if (on) Color(0xFF00C2E0) else Color(0xFF00C2E0).copy(alpha = 0.15f), tween(250)); val circleOffset by animateDpAsState(if (on) 22.dp else 2.dp, tween(250)); Box(modifier = Modifier.width(46.dp).height(26.dp).background(bgColor, RoundedCornerShape(13.dp)).clickable { onToggle(!on) }) { Box(modifier = Modifier.size(22.dp).offset(x = circleOffset, y = 2.dp).background(Color.White, CircleShape).shadow(2.dp, CircleShape)) } }
@Composable
fun CheckboxRow(title: String, subtitle: String, isChecked: Boolean, onCheckedChange: (Boolean) -> Unit) { Row(modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!isChecked) }.padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) { val bgColor by animateColorAsState(if (isChecked) Color(0xFF00C2E0) else Color.White, tween(200)); val borderColor by animateColorAsState(if (isChecked) Color.Transparent else Color(0xFF00C2E0).copy(alpha = 0.3f), tween(200)); Box(modifier = Modifier.size(22.dp).background(bgColor, RoundedCornerShape(7.dp)).border(2.dp, borderColor, RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) { if (isChecked) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(16.dp)) }; Spacer(modifier = Modifier.width(16.dp)); Column(modifier = Modifier.weight(1f)) { Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A5B93)); Text(subtitle, fontSize = 12.sp, color = Color(0xFF7AAFC8), modifier = Modifier.padding(top = 2.dp)) } } }