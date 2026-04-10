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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DeviceSettingsScreen(
    currentDeviceName: String,
    currentWifiName: String, // <-- Recebe o nome da Rede!
    onNavigateBack: () -> Unit,
    onNameChanged: (String) -> Unit,
    onDeviceRemoved: () -> Unit,
    onChangeWifi: () -> Unit // <-- Recebe a ação para mudar o Wi-Fi
) {
    val colorPrimaryDark = Color(0xFF1A5B93)
    val colorBackground = Color(0xFFF2FBFF)
    val colorDanger = Color(0xFFE53935)

    var showRenameDialog by remember { mutableStateOf(false) }
    var showRemoveDialog by remember { mutableStateOf(false) }
    var tempName by remember { mutableStateOf(currentDeviceName) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Definições do Estendal", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colorPrimaryDark) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Voltar", tint = colorPrimaryDark) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colorBackground)
            )
        },
        containerColor = colorBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()).padding(24.dp)
        ) {
            // --- CABEÇALHO DO DISPOSITIVO ---
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.size(80.dp).background(Color(0xFFE5FAFD), CircleShape).border(2.dp, Color(0xFF00C2E0).copy(alpha = 0.3f), CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Checkroom, contentDescription = null, tint = Color(0xFF00C2E0), modifier = Modifier.size(40.dp)) }
                Spacer(modifier = Modifier.height(16.dp))
                Text(currentDeviceName, fontSize = 22.sp, fontWeight = FontWeight.Black, color = colorPrimaryDark)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) { Box(modifier = Modifier.size(8.dp).background(Color(0xFF00C2E0), CircleShape)); Spacer(modifier = Modifier.width(6.dp)); Text("Online e Ligado", fontSize = 14.sp, color = Color(0xFF7AAFC8), fontWeight = FontWeight.Bold) }
            }

            Spacer(modifier = Modifier.height(40.dp))

            // --- GERAL ---
            Text("GERAL", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF94B8CC), modifier = Modifier.padding(bottom = 8.dp, start = 8.dp))
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp), modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsRow(icon = Icons.Rounded.Edit, iconColor = colorPrimaryDark, title = "Nome do Dispositivo", subtitle = currentDeviceName, onClick = { tempName = currentDeviceName; showRenameDialog = true })
                    HorizontalDivider(color = Color(0xFFF0F5F9))
                    SettingsRow(icon = Icons.Rounded.BatteryFull, iconColor = Color(0xFF4CAF50), title = "Nível de Bateria", subtitle = "87% (Bom estado)")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // --- REDE ---
            Text("REDE E LIGAÇÃO", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF94B8CC), modifier = Modifier.padding(bottom = 8.dp, start = 8.dp))
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp), modifier = Modifier.fillMaxWidth()) {
                Column {
                    // MUDANÇA AQUI: Mostra o nome real da rede!
                    SettingsRow(icon = Icons.Rounded.Wifi, iconColor = Color(0xFF00C2E0), title = "Rede Wi-Fi", subtitle = "$currentWifiName (Forte)")
                    HorizontalDivider(color = Color(0xFFF0F5F9))
                    // MUDANÇA AQUI: Botão com função de clique!
                    SettingsRow(icon = Icons.Rounded.SyncAlt, iconColor = colorPrimaryDark, title = "Mudar Rede Wi-Fi", subtitle = "Requer emparelhamento Bluetooth", onClick = { onChangeWifi() })
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // --- ZONA DE PERIGO ---
            Text("ZONA DE PERIGO", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = colorDanger.copy(alpha = 0.7f), modifier = Modifier.padding(bottom = 8.dp, start = 8.dp))
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF5F5)), elevation = CardDefaults.cardElevation(defaultElevation = 0.dp), modifier = Modifier.fillMaxWidth().border(1.dp, colorDanger.copy(alpha = 0.2f), RoundedCornerShape(20.dp))) {
                Column {
                    SettingsRow(icon = Icons.Rounded.RestartAlt, iconColor = colorDanger, title = "Reiniciar Estendal", subtitle = "Desliga e volta a ligar o sistema", textColor = colorDanger)
                    HorizontalDivider(color = colorDanger.copy(alpha = 0.1f))
                    SettingsRow(icon = Icons.Rounded.DeleteOutline, iconColor = colorDanger, title = "Remover Dispositivo", subtitle = "Apaga o estendal da tua conta", textColor = colorDanger, onClick = { showRemoveDialog = true })
                }
            }
        }
    }

    // POP-UPS
    if (showRenameDialog) {
        AlertDialog(onDismissRequest = { showRenameDialog = false }, containerColor = Color.White, title = { Text("Mudar Nome", fontWeight = FontWeight.Bold, color = colorPrimaryDark) }, text = { OutlinedTextField(value = tempName, onValueChange = { tempName = it }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF00C2E0))) }, confirmButton = { Button(onClick = { onNameChanged(tempName); showRenameDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C2E0))) { Text("Guardar", color = Color.White, fontWeight = FontWeight.Bold) } }, dismissButton = { TextButton(onClick = { showRenameDialog = false }) { Text("Cancelar", color = Color(0xFF7AAFC8)) } })
    }

    if (showRemoveDialog) {
        AlertDialog(onDismissRequest = { showRemoveDialog = false }, containerColor = Color.White, icon = { Icon(Icons.Rounded.Warning, contentDescription = null, tint = colorDanger, modifier = Modifier.size(32.dp)) }, title = { Text("Remover Estendal?", fontWeight = FontWeight.Bold, color = colorDanger) }, text = { Text("Tens a certeza que queres remover '$currentDeviceName'? Vais deixar de ter acesso aos sensores e controlo.", color = Color(0xFF1A5B93)) }, confirmButton = { Button(onClick = { showRemoveDialog = false; onDeviceRemoved() }, colors = ButtonDefaults.buttonColors(containerColor = colorDanger)) { Text("Sim, Remover", color = Color.White, fontWeight = FontWeight.Bold) } }, dismissButton = { TextButton(onClick = { showRemoveDialog = false }) { Text("Cancelar", color = Color(0xFF7AAFC8)) } })
    }
}

@Composable
fun SettingsRow(icon: ImageVector, iconColor: Color, title: String, subtitle: String? = null, textColor: Color = Color(0xFF1A5B93), onClick: (() -> Unit)? = null) {
    Row(modifier = Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable { onClick() } else Modifier).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(40.dp).background(iconColor.copy(alpha = 0.1f), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp)) }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) { Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = textColor); if (subtitle != null) { Text(subtitle, fontSize = 13.sp, color = textColor.copy(alpha = 0.6f), modifier = Modifier.padding(top = 2.dp)) } }
        if (onClick != null) { Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color(0xFF94B8CC)) }
    }
}