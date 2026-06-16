@file:OptIn(ExperimentalMaterial3Api::class)

package com.smartclothesline.esntendalapp.ui.screens

import android.widget.Toast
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartclothesline.esntendalapp.api.GenericResponse
import com.smartclothesline.esntendalapp.api.RemoveDeviceRequest
import com.smartclothesline.esntendalapp.api.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

@Composable
fun DeviceSettingsScreen(
    currentDeviceName: String,
    currentWifiName: String,
    onNavigateBack: () -> Unit,
    onNameChanged: (String) -> Unit,
    onDeviceRemoved: () -> Unit,
    onChangeWifi: () -> Unit
) {
    val colorPrimaryDark = Color(0xFF1A5B93)
    val colorBackground = Color(0xFFF2FBFF)
    val colorDanger = Color(0xFFE53935)

    val context = LocalContext.current

    var showRenameDialog by remember { mutableStateOf(false) }
    var showRemoveDialog by remember { mutableStateOf(false) }

    var displayName by remember { mutableStateOf(currentDeviceName) }
    var tempName by remember { mutableStateOf(displayName) }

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
                Text(displayName, fontSize = 22.sp, fontWeight = FontWeight.Black, color = colorPrimaryDark)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) { Box(modifier = Modifier.size(8.dp).background(Color(0xFF00C2E0), CircleShape)); Spacer(modifier = Modifier.width(6.dp)); Text("Online e Ligado", fontSize = 14.sp, color = Color(0xFF7AAFC8), fontWeight = FontWeight.Bold) }
            }

            Spacer(modifier = Modifier.height(40.dp))

            // --- GERAL ---
            Text("GERAL", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF94B8CC), modifier = Modifier.padding(bottom = 8.dp, start = 8.dp))
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp), modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsRow(
                        icon = Icons.Rounded.Edit,
                        iconColor = colorPrimaryDark,
                        title = "Nome do Dispositivo",
                        subtitle = displayName,
                        onClick = { tempName = displayName; showRenameDialog = true }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // --- ZONA DE PERIGO ---
            Text("ZONA DE PERIGO", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = colorDanger.copy(alpha = 0.7f), modifier = Modifier.padding(bottom = 8.dp, start = 8.dp))
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF5F5)), elevation = CardDefaults.cardElevation(defaultElevation = 0.dp), modifier = Modifier.fillMaxWidth().border(1.dp, colorDanger.copy(alpha = 0.2f), RoundedCornerShape(20.dp))) {
                Column {
                    SettingsRow(icon = Icons.Rounded.DeleteOutline, iconColor = colorDanger, title = "Remover Dispositivo", subtitle = "Apaga o estendal da tua conta", textColor = colorDanger, onClick = { showRemoveDialog = true })
                }
            }
        }
    }

    // === POP-UP DE ALTERAR NOME (O QUE FALTAVA) ===
    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = Color.White,
            icon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = colorPrimaryDark, modifier = Modifier.size(32.dp)) },
            title = { Text("Alterar Nome", fontWeight = FontWeight.Bold, color = colorPrimaryDark) },
            text = {
                OutlinedTextField(
                    value = tempName,
                    onValueChange = { tempName = it },
                    label = { Text("Novo Nome") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF00C2E0))
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        displayName = tempName
                        onNameChanged(tempName) // Avisa a navegação que o nome mudou
                        showRenameDialog = false
                        Toast.makeText(context, "Nome atualizado!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C2E0))
                ) { Text("Guardar", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancelar", color = Color(0xFF7AAFC8)) }
            }
        )
    }

    // === POP-UP DE REMOVER (JÁ EXISTIA) ===
    if (showRemoveDialog) {
        AlertDialog(
            onDismissRequest = { showRemoveDialog = false },
            containerColor = Color.White,
            icon = { Icon(Icons.Rounded.Warning, contentDescription = null, tint = colorDanger, modifier = Modifier.size(32.dp)) },
            title = { Text("Remover Estendal?", fontWeight = FontWeight.Bold, color = colorDanger) },
            text = { Text("Tens a certeza que queres remover '${displayName}'? Vais deixar de ter acesso aos sensores e controlo.", color = Color(0xFF1A5B93)) },
            confirmButton = {
                Button(
                    onClick = {
                        RetrofitClient.instance.removeDevice(RemoveDeviceRequest(nome_estendal = displayName))
                            .enqueue(object : Callback<GenericResponse> {
                                override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                                    if (response.isSuccessful && response.body()?.ok == true) {
                                        Toast.makeText(context, "Estendal removido com sucesso!", Toast.LENGTH_SHORT).show()
                                        showRemoveDialog = false
                                        onDeviceRemoved()
                                    } else {
                                        Toast.makeText(context, "Erro ao remover: ${response.body()?.error}", Toast.LENGTH_LONG).show()
                                    }
                                }
                                override fun onFailure(call: Call<GenericResponse>, t: Throwable) {
                                    Toast.makeText(context, "Falha de ligação ao servidor.", Toast.LENGTH_SHORT).show()
                                }
                            })
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colorDanger)
                ) { Text("Sim, Remover", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showRemoveDialog = false }) { Text("Cancelar", color = Color(0xFF7AAFC8)) } }
        )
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