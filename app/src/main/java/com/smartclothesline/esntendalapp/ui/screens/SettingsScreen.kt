@file:OptIn(ExperimentalMaterial3Api::class)

package com.smartclothesline.esntendalapp.ui.screens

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartclothesline.esntendalapp.api.*
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

@Composable
fun SettingsScreen(
    username: String,
    onNavigateToHome: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToProfile: () -> Unit = {},
    onNavigateToDeviceSettings: (String) -> Unit,
    onLogout: () -> Unit
) {
    val colorPrimaryDark = Color(0xFF1A5B93)
    val colorCyan = Color(0xFF00C2E0)
    val colorBackground = Color(0xFFF0FBFF)

    // --- ESTADOS DA API E DA GAVETA ---
    var hasDevice by remember { mutableStateOf(false) }
    var meusEstendais by remember { mutableStateOf<List<EstendalResumo>>(emptyList()) }
    var displayName by remember { mutableStateOf(username) }
    var isLoading by remember { mutableStateOf(true) }

    // Controladores da Gaveta (Pop-up inferior)
    var showDeviceMenu by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(username) {
        RetrofitClient.instance.getDeviceState(username).enqueue(object : Callback<DashboardResponse> {
            override fun onResponse(call: Call<DashboardResponse>, response: Response<DashboardResponse>) {
                isLoading = false
                if (response.isSuccessful && response.body()?.ok == true) {
                    val data = response.body()!!
                    hasDevice = data.has_device
                    meusEstendais = data.lista_estendais ?: emptyList()
                    if (!data.username.isNullOrEmpty()) {
                        displayName = data.username
                    }
                }
            }
            override fun onFailure(call: Call<DashboardResponse>, t: Throwable) {
                isLoading = false
            }
        })
    }

    Scaffold(
        topBar = { TopAppBar(title = { Column { Text("Definições", fontSize = 18.sp, fontWeight = FontWeight.Black, color = colorPrimaryDark); Text("Conta e preferências", fontSize = 12.sp, color = Color(0xFF7AAFC8)) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White.copy(alpha = 0.9f))) },
        bottomBar = { CustomBottomBar(currentTab = "settings", onHomeClick = onNavigateToHome, onHistoryClick = onNavigateToHistory) },
        containerColor = colorBackground
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Spacer(modifier = Modifier.height(16.dp))

            // --- PERFIL DO UTILIZADOR ---
            Card(
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, colorCyan.copy(alpha = 0.14f), RoundedCornerShape(20.dp)).clickable { onNavigateToProfile() }
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(4.dp).background(Brush.horizontalGradient(listOf(colorCyan, colorPrimaryDark))))
                Row(modifier = Modifier.fillMaxWidth().background(Color.White).padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(54.dp).background(Brush.linearGradient(listOf(colorCyan, colorPrimaryDark)), RoundedCornerShape(14.dp)).shadow(8.dp, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                        Text(displayName.take(1).uppercase(), fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color.White)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = displayName, fontSize = 16.sp, fontWeight = FontWeight.Black, color = colorPrimaryDark, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text("Gerir Perfil da Conta", fontSize = 13.sp, color = Color(0xFF7AAFC8))
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color(0xFFB0D0DE))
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

            // --- DISPOSITIVO E SUPORTE ---
            SectionTitle("Sistema")
            SettingsCard {
                if (isLoading) {
                    Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = colorCyan, modifier = Modifier.size(24.dp)) }
                    HorizontalDivider(color = colorCyan.copy(alpha = 0.08f))
                } else {
                    // APENAS UM BOTÃO QUE ABRE A GAVETA!
                    val qtd = meusEstendais.size
                    val subtitulo = if (qtd == 0) "Nenhum estendal" else if (qtd == 1) "1 dispositivo associado" else "$qtd dispositivos associados"

                    AppSettingRow(
                        icon = Icons.Rounded.Devices,
                        iconColor = colorCyan,
                        title = "Os Meus Dispositivos",
                        subtitle = subtitulo,
                        modifier = Modifier.clickable { if (hasDevice) showDeviceMenu = true }
                    ) {
                        Icon(Icons.Rounded.ChevronRight, null, tint = Color(0xFFB0D0DE))
                    }
                    HorizontalDivider(color = colorCyan.copy(alpha = 0.08f))
                }

                // Suporte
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

    // --- A GAVETA (POP-UP) DOS ESTENDAIS ---
    if (showDeviceMenu) {
        ModalBottomSheet(onDismissRequest = { showDeviceMenu = false }, sheetState = sheetState, containerColor = Color.White, dragHandle = { BottomSheetDefaults.DragHandle(color = Color(0xFFD9E2E8)) }) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 40.dp)) {
                Text("Gerir Dispositivos", fontSize = 20.sp, fontWeight = FontWeight.Black, color = colorPrimaryDark)
                Text("Escolhe o estendal que pretendes configurar.", fontSize = 14.sp, color = Color(0xFF7AAFC8))
                Spacer(modifier = Modifier.height(24.dp))

                meusEstendais.forEach { estendal ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                            .clickable {
                                showDeviceMenu = false
                                onNavigateToDeviceSettings(estendal.nome)
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(40.dp).background(Color(0xFFF0F5F9), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Wifi, contentDescription = null, tint = colorPrimaryDark)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(estendal.nome, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = colorPrimaryDark)
                            Text("Online · Firmware v2.4.1", fontSize = 12.sp, color = Color(0xFF7AAFC8))
                        }
                        Icon(Icons.Rounded.Settings, contentDescription = "Definições", tint = colorCyan)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
fun SectionTitle(text: String) { Text(text, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7AAFC8), modifier = Modifier.padding(bottom = 10.dp, start = 8.dp).fillMaxWidth()) }
@Composable
fun SettingsCard(content: @Composable ColumnScope.() -> Unit) { Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.82f)), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFF00C2E0).copy(alpha = 0.14f), RoundedCornerShape(24.dp)), content = content) }
@Composable
fun AppSettingRow(icon: ImageVector, iconColor: Color, title: String, subtitle: String, modifier: Modifier = Modifier, trailingContent: @Composable () -> Unit) { Row(modifier = Modifier.fillMaxWidth().then(modifier).padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) { Box(modifier = Modifier.size(36.dp).background(iconColor.copy(alpha = 0.09f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = iconColor, modifier = Modifier.size(16.dp)) }; Spacer(modifier = Modifier.width(16.dp)); Column(modifier = Modifier.weight(1f)) { Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A5B93)); Text(subtitle, fontSize = 12.sp, color = Color(0xFF7AAFC8), modifier = Modifier.padding(top = 2.dp)) }; trailingContent() } }