@file:OptIn(ExperimentalMaterial3Api::class)

package com.smartclothesline.esntendalapp.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartclothesline.esntendalapp.api.GenericResponse
import com.smartclothesline.esntendalapp.api.RetrofitClient
import com.smartclothesline.esntendalapp.api.UserProfileResponse
import com.smartclothesline.esntendalapp.api.UserProfileUpdateRequest
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

@Composable
fun ProfileScreen(
    username: String, // O email ou username usado no login para fazer a pesquisa
    onNavigateBack: () -> Unit
) {
    val colorPrimaryDark = Color(0xFF1A5B93)
    val colorCyan = Color(0xFF00C2E0)
    val colorBackground = Color(0xFFF0FBFF)

    val context = LocalContext.current
    var isSaving by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }

    // --- MAPEAMENTO IGUAL AO SITE ---
    var usernameDb by remember { mutableStateOf("") } // O primeiro campo "Nome" (Username)
    var email by remember { mutableStateOf(username) } // O campo "Email"
    var nome by remember { mutableStateOf("") }       // O segundo campo "Nome" (First Name)
    var apelido by remember { mutableStateOf("") }    // O campo "Apelido"
    var telemovel by remember { mutableStateOf("") }  // O campo "Número de Telemóvel"
    var novaPassword by remember { mutableStateOf("") }

    LaunchedEffect(username) {
        RetrofitClient.instance.getUserProfile(username).enqueue(object : Callback<UserProfileResponse> {
            override fun onResponse(call: Call<UserProfileResponse>, response: Response<UserProfileResponse>) {
                isLoading = false
                if (response.isSuccessful && response.body()?.ok == true) {
                    val data = response.body()!!
                    usernameDb = data.username ?: ""
                    email = data.email ?: username
                    nome = data.first_name ?: ""
                    apelido = data.last_name ?: ""
                    // Se o telemóvel vier como "None" do Django, limpamos para ficar bonito
                    telemovel = if (data.phone_number == "None") "" else (data.phone_number ?: "")
                }
            }
            override fun onFailure(call: Call<UserProfileResponse>, t: Throwable) {
                isLoading = false
                Toast.makeText(context, "Erro ao carregar o perfil.", Toast.LENGTH_SHORT).show()
            }
        })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gerir Perfil", fontSize = 18.sp, fontWeight = FontWeight.Black, color = colorPrimaryDark) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Voltar", tint = colorPrimaryDark)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colorBackground)
            )
        },
        containerColor = colorBackground
    ) { innerPadding ->
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colorCyan)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(20.dp))

                // Avatar Icon
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .background(colorCyan.copy(alpha = 0.15f), CircleShape)
                        .border(2.2.dp, colorCyan.copy(alpha = 0.3f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = colorCyan, modifier = Modifier.size(40.dp))
                }

                Spacer(modifier = Modifier.height(12.dp))

                // --- TÍTULO DINÂMICO INTELIGENTE ---
                val nomeExibicao = if (nome.isNotEmpty()) nome else usernameDb
                Text("Conta do $nomeExibicao", fontSize = 20.sp, fontWeight = FontWeight.Black, color = colorPrimaryDark)
                Text(email, fontSize = 14.sp, color = Color(0xFF7AAFC8))

                Spacer(modifier = Modifier.height(32.dp))

                // --- OS CAMPOS NA ORDEM EXATA DO SITE ---
                ProfileTextField(label = "Nome de Utilizador", value = usernameDb, onValueChange = { usernameDb = it })
                ProfileTextField(label = "Email", value = email, onValueChange = { email = it })
                ProfileTextField(label = "Nome", value = nome, onValueChange = { nome = it })
                ProfileTextField(label = "Apelido", value = apelido, onValueChange = { apelido = it })
                ProfileTextField(label = "Número de Telemóvel", value = telemovel, onValueChange = { telemovel = it })

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = novaPassword,
                    onValueChange = { novaPassword = it },
                    label = { Text("Nova Password", color = Color(0xFF7AAFC8)) },
                    placeholder = { Text("Deixar em branco para não alterar") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colorCyan,
                        unfocusedBorderColor = Color(0xFFE2E8F0),
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    )
                )

                // Dicas de segurança da password
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                    Text("• Pelo menos 8 caracteres", fontSize = 11.sp, color = Color(0xFF94B8CC))
                    Text("• Pelo menos 1 letra maiúscula", fontSize = 11.sp, color = Color(0xFF94B8CC))
                    Text("• Pelo menos 1 letra minúscula", fontSize = 11.sp, color = Color(0xFF94B8CC))
                    Text("• Pelo menos 1 número", fontSize = 11.sp, color = Color(0xFF94B8CC))
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Botão Guardar Alterações
                Button(
                    onClick = {
                        isSaving = true // Liga o ícone de carregamento

                        // Empacota os dados todos!
                        val updateRequest = UserProfileUpdateRequest(
                            old_username = username, // O email/username original para o Django não se perder
                            username = usernameDb,
                            email = email,
                            first_name = nome,
                            last_name = apelido,
                            phone_number = telemovel,
                            password = novaPassword.ifEmpty { null }
                        )

                        // Envia para o servidor
                        RetrofitClient.instance.updateUserProfile(updateRequest).enqueue(object : Callback<GenericResponse> {
                            override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                                isSaving = false
                                if (response.isSuccessful && response.body()?.ok == true) {
                                    Toast.makeText(context, "Perfil guardado com sucesso!", Toast.LENGTH_SHORT).show()
                                    novaPassword = "" // Limpa o campo da password por segurança
                                } else {
                                    Toast.makeText(context, "Erro: ${response.body()?.error ?: "Desconhecido"}", Toast.LENGTH_LONG).show()
                                }
                            }

                            override fun onFailure(call: Call<GenericResponse>, t: Throwable) {
                                isSaving = false
                                Toast.makeText(context, "Erro de ligação ao servidor.", Toast.LENGTH_SHORT).show()
                            }
                        })
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colorCyan),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Text("Guardar Alterações", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

// ---> A FUNÇÃO QUE DESENHA AS CAIXAS ESTÁ AQUI! <---
@Composable
fun ProfileTextField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = Color(0xFF7AAFC8)) },
        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color(0xFF00C2E0),
            unfocusedBorderColor = Color(0xFFE2E8F0),
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White
        )
    )
}