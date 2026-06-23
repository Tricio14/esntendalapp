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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartclothesline.esntendalapp.api.GenericResponse
import com.smartclothesline.esntendalapp.api.GetGuestsResponse
import com.smartclothesline.esntendalapp.api.RemoveDeviceRequest
import com.smartclothesline.esntendalapp.api.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

@Composable
fun DeviceSettingsScreen(
    currentUser: String, // O GPS agora diz-nos quem está a usar o telemóvel
    currentDeviceName: String,
    currentWifiName: String,
    onNavigateBack: () -> Unit,
    onNameChanged: (String) -> Unit,
    onDeviceRemoved: () -> Unit,
    onChangeWifi: () -> Unit,
    onNavigateToSharedMembers: (String) -> Unit
) {
    val colorPrimaryDark = Color(0xFF1A5B93)
    val colorBackground = Color(0xFFF2FBFF)
    val colorDanger = Color(0xFFE53935)

    val context = LocalContext.current

    var showRenameDialog by remember { mutableStateOf(false) }
    var showRemoveDialog by remember { mutableStateOf(false) }

    var displayName by remember { mutableStateOf(currentDeviceName) }
    var tempName by remember { mutableStateOf(displayName) }

    // Estado para guardar se o utilizador é DONO ou MEMBRO
    var myRole by remember { mutableStateOf("loading") }

    LaunchedEffect(displayName) {
        RetrofitClient.instance.getGuests(displayName).enqueue(object : Callback<GetGuestsResponse> {
            override fun onResponse(call: Call<GetGuestsResponse>, response: Response<GetGuestsResponse>) {
                if (response.isSuccessful) {
                    val body = response.body()
                    val guests = body?.guests ?: emptyList()

                    val me = guests.find {
                        it.email.trim().equals(currentUser.trim(), ignoreCase = true)
                    }

                    if (me != null) {
                        myRole = me.role
                        android.util.Log.d("DEBUG_ESTENDAL", "ROLE ENCONTRADA: ${me.role} para o e-mail: ${me.email}")
                    } else {
                        myRole = "member"
                        android.util.Log.d("DEBUG_ESTENDAL", "E-mail não encontrado na lista, assumindo member.")
                    }
                } else {
                    android.util.Log.e("DEBUG_ESTENDAL", "Erro API: ${response.code()}")
                    myRole = "member"
                }
            }
            override fun onFailure(call: Call<GetGuestsResponse>, t: Throwable) {
                android.util.Log.e("DEBUG_ESTENDAL", "Falha rede: ${t.message}")
                myRole = "member"
            }
        })
    }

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

                Spacer(modifier = Modifier.height(8.dp))

                // === ETIQUETA DINÂMICA (DONO / MEMBRO) ===
                if (myRole == "owner") {
                    Row(modifier = Modifier.background(Color(0xFFE8F5E9), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Dono Principal", fontSize = 12.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                    }
                } else if (myRole == "member") {
                    Row(modifier = Modifier.background(Color(0xFFFFF3E0), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = Color(0xFFFF9800), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Membro Convidado", fontSize = 12.sp, color = Color(0xFFE65100), fontWeight = FontWeight.Bold)
                    }
                }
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
                        onClick = {
                            if (myRole == "owner") {
                                tempName = displayName; showRenameDialog = true
                            } else {
                                Toast.makeText(context, "Apenas o dono pode mudar o nome do estendal.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // --- PARTILHA E CONVIDADOS ---
            Text("PARTILHA E CONVIDADOS", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF94B8CC), modifier = Modifier.padding(bottom = 8.dp, start = 8.dp))
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp), modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsRow(
                        icon = Icons.Rounded.Group,
                        iconColor = colorPrimaryDark,
                        title = "Membros do Estendal",
                        subtitle = "Ver quem tem acesso",
                        onClick = { onNavigateToSharedMembers(displayName) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // --- ZONA DE PERIGO DINÂMICA ---
            Text("ZONA DE PERIGO", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = colorDanger.copy(alpha = 0.7f), modifier = Modifier.padding(bottom = 8.dp, start = 8.dp))
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF5F5)), elevation = CardDefaults.cardElevation(defaultElevation = 0.dp), modifier = Modifier.fillMaxWidth().border(1.dp, colorDanger.copy(alpha = 0.2f), RoundedCornerShape(20.dp))) {
                Column {
                    val titleText = if (myRole == "owner") "Remover Dispositivo" else "Sair do Estendal"
                    val subText = if (myRole == "owner") "Apaga o estendal da tua conta para sempre" else "Deixas de ter acesso a este estendal"
                    val iconVector = if (myRole == "owner") Icons.Rounded.DeleteOutline else Icons.Rounded.DirectionsRun

                    SettingsRow(icon = iconVector, iconColor = colorDanger, title = titleText, subtitle = subText, textColor = colorDanger, onClick = { showRemoveDialog = true })
                }
            }
        }
    }

    // === POP-UP DE ALTERAR NOME (Apenas Dono chega aqui) ===
    if (showRenameDialog) {
        // ... (Fica igual ao que te mandei antes, omitido aqui para não encher o ecrã)
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = Color.White,
            title = { Text("Alterar Nome", fontWeight = FontWeight.Bold, color = colorPrimaryDark) },
            text = { OutlinedTextField(value = tempName, onValueChange = { tempName = it }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                Button(onClick = { displayName = tempName; onNameChanged(tempName); showRenameDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C2E0))) { Text("Guardar", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showRenameDialog = false }) { Text("Cancelar") } }
        )
    }

    // === POP-UP DE REMOVER OU SAIR ===
    if (showRemoveDialog) {
        val dialogTitle = if (myRole == "owner") "Remover Estendal?" else "Sair do Estendal?"
        val dialogText = if (myRole == "owner") "Tens a certeza que queres remover '${displayName}'?" else "Queres mesmo sair e deixar de ter acesso ao '${displayName}'?"

        AlertDialog(
            onDismissRequest = { showRemoveDialog = false },
            containerColor = Color.White,
            icon = { Icon(Icons.Rounded.Warning, contentDescription = null, tint = colorDanger, modifier = Modifier.size(32.dp)) },
            title = { Text(dialogTitle, fontWeight = FontWeight.Bold, color = colorDanger) },
            text = { Text(dialogText, color = Color(0xFF1A5B93)) },
            confirmButton = {
                Button(
                    onClick = {
                        val request = RemoveDeviceRequest(nome_estendal = displayName)

                        // Lógica dupla: Se for dono, remove o estendal. Se for membro, foge!
                        val apiCall = if (myRole == "owner") RetrofitClient.instance.removeDevice(request) else RetrofitClient.instance.leaveRack(request)

                        apiCall.enqueue(object : Callback<GenericResponse> {
                            override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                                if (response.isSuccessful && response.body()?.ok == true) {
                                    Toast.makeText(context, "Feito com sucesso!", Toast.LENGTH_SHORT).show()
                                    showRemoveDialog = false
                                    onDeviceRemoved() // Navega para o Início
                                } else {
                                    Toast.makeText(context, response.body()?.error ?: "Erro na ação.", Toast.LENGTH_LONG).show()
                                }
                            }
                            override fun onFailure(call: Call<GenericResponse>, t: Throwable) {
                                Toast.makeText(context, "Falha de ligação ao servidor.", Toast.LENGTH_SHORT).show()
                            }
                        })
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colorDanger)
                ) { Text(if (myRole == "owner") "Sim, Remover" else "Sim, Sair", color = Color.White, fontWeight = FontWeight.Bold) }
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