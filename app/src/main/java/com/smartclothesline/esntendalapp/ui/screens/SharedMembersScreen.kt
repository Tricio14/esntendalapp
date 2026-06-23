package com.smartclothesline.esntendalapp.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartclothesline.esntendalapp.api.*
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharedMembersScreen(
    deviceName: String,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val colorBackground = Color(0xFFF5F5F5)

    var guests by remember { mutableStateOf<List<GuestUser>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    // Controlos do painel de convidar (Bottom Sheet)
    var showInviteSheet by remember { mutableStateOf(false) }
    var emailInput by remember { mutableStateOf("") }
    var isInviting by remember { mutableStateOf(false) }

    // Controlos do pop-up de remover
    var showRemoveDialog by remember { mutableStateOf(false) }
    var guestToRemove by remember { mutableStateOf<GuestUser?>(null) }

    // --- CARREGAR OS MEMBROS DO SERVIDOR ---
    fun loadGuests() {
        isLoading = true
        RetrofitClient.instance.getGuests(deviceName).enqueue(object : Callback<GetGuestsResponse> {
            override fun onResponse(call: Call<GetGuestsResponse>, response: Response<GetGuestsResponse>) {
                isLoading = false
                if (response.isSuccessful && response.body()?.ok == true) {
                    guests = response.body()?.guests ?: emptyList()
                }
            }
            override fun onFailure(call: Call<GetGuestsResponse>, t: Throwable) {
                isLoading = false
                Toast.makeText(context, "Erro de ligação ao carregar membros.", Toast.LENGTH_SHORT).show()
            }
        })
    }

    // Carrega assim que a página abre
    LaunchedEffect(deviceName) {
        loadGuests()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(end = 48.dp)) {
                        Text(deviceName, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        Text("Meus dispositivos", fontSize = 12.sp, color = Color.Gray)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Voltar", tint = Color.Black) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colorBackground)
            )
        },
        containerColor = colorBackground,
        // BOTÃO GIGANTE NO FUNDO DO ECRÃ
        bottomBar = {
            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Button(
                    onClick = { showInviteSheet = true },
                    modifier = Modifier.fillMaxWidth(0.9f).height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE5DECC)),
                    shape = RoundedCornerShape(25.dp)
                ) {
                    Text("Adicionar contactos", color = Color(0xFF6B5E43), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp)) {

            Text("Recentes", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.Black, modifier = Modifier.padding(bottom = 12.dp, start = 8.dp))

            if (isLoading) {
                Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (guests.isEmpty()) {
                Text("Sem convidados ainda.", modifier = Modifier.padding(8.dp), color = Color.Gray)
            } else {
                LazyColumn {
                    items(guests) { guest ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.size(48.dp).background(if (guest.role == "owner") Color(0xFF1A5B93) else Color.LightGray, CircleShape), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White)
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(guest.username, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.Black)
                                    Text(if (guest.role == "owner") "Dono Principal" else guest.email, fontSize = 13.sp, color = Color.Gray)
                                }

                                if (guest.role == "owner") {
                                    Text("Dono", fontSize = 14.sp, color = Color(0xFF94B8CC), fontWeight = FontWeight.Medium)
                                } else {
                                    // Ícone para remover convidado
                                    IconButton(onClick = { guestToRemove = guest; showRemoveDialog = true }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remover", tint = Color(0xFFE53935))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // === PAINEL PARA ESCREVER O E-MAIL DO CONVIDADO ===
    if (showInviteSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showInviteSheet = false },
            sheetState = sheetState,
            containerColor = Color.White
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(24.dp).padding(bottom = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Convidar Membro", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color(0xFF1A5B93))
                Spacer(modifier = Modifier.height(8.dp))
                Text("Escreve o e-mail da pessoa que queres convidar.", fontSize = 14.sp, color = Color.Gray)
                Spacer(modifier = Modifier.height(24.dp))

                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = { Text("E-mail do convidado") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        if (emailInput.isNotBlank()) {
                            isInviting = true
                            RetrofitClient.instance.inviteGuest(InviteRequest(deviceName, emailInput)).enqueue(object : Callback<GenericResponse> {
                                override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                                    isInviting = false
                                    if (response.isSuccessful && response.body()?.ok == true) {
                                        Toast.makeText(context, "Convite enviado com sucesso!", Toast.LENGTH_SHORT).show()
                                        showInviteSheet = false
                                        emailInput = ""
                                        loadGuests() // Recarrega a lista para mostrar o novo membro
                                    } else {
                                        Toast.makeText(context, response.body()?.error ?: "Erro ao convidar.", Toast.LENGTH_LONG).show()
                                    }
                                }
                                override fun onFailure(call: Call<GenericResponse>, t: Throwable) {
                                    isInviting = false
                                    Toast.makeText(context, "Erro de rede.", Toast.LENGTH_SHORT).show()
                                }
                            })
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C2E0)),
                    shape = RoundedCornerShape(25.dp),
                    enabled = !isInviting
                ) {
                    if (isInviting) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                    else Text("Enviar Convite", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // === POP-UP PARA REMOVER CONVIDADO ===
    if (showRemoveDialog && guestToRemove != null) {
        AlertDialog(
            onDismissRequest = { showRemoveDialog = false },
            containerColor = Color.White,
            title = { Text("Remover Membro?", fontWeight = FontWeight.Bold, color = Color(0xFFE53935)) },
            text = { Text("Tens a certeza que queres remover ${guestToRemove!!.username} do estendal?") },
            confirmButton = {
                Button(
                    onClick = {
                        RetrofitClient.instance.removeGuest(RemoveGuestRequest(deviceName, guestToRemove!!.id)).enqueue(object : Callback<GenericResponse> {
                            override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                                if (response.isSuccessful && response.body()?.ok == true) {
                                    Toast.makeText(context, "Membro removido.", Toast.LENGTH_SHORT).show()
                                    showRemoveDialog = false
                                    loadGuests() // Atualiza a lista
                                } else {
                                    Toast.makeText(context, response.body()?.error ?: "Erro ao remover.", Toast.LENGTH_LONG).show()
                                }
                            }
                            override fun onFailure(call: Call<GenericResponse>, t: Throwable) {
                                Toast.makeText(context, "Falha de ligação.", Toast.LENGTH_SHORT).show()
                            }
                        })
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935))
                ) { Text("Sim, Remover") }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveDialog = false }) { Text("Cancelar", color = Color.Gray) }
            }
        )
    }
}