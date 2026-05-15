@file:OptIn(ExperimentalMaterial3Api::class)

package com.smartclothesline.esntendalapp.ui.screens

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartclothesline.esntendalapp.api.RetrofitClient
import com.smartclothesline.esntendalapp.api.UserProfileResponse
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

@Composable
fun ProfileScreen(
    username: String, // A chave para ir buscar os dados (normalmente o email)
    onNavigateBack: () -> Unit
) {
    val colorPrimaryDark = Color(0xFF1A5B93)
    val colorCyan = Color(0xFF00C2E0)
    val colorBackground = Color(0xFFF0FBFF)

    var isLoading by remember { mutableStateOf(true) }

    // Variáveis para os campos de texto
    var nome by remember { mutableStateOf("") }
    var apelido by remember { mutableStateOf("") }
    var email by remember { mutableStateOf(username) } // Começa com o email do login
    var telemovel by remember { mutableStateOf("") }
    var novaPassword by remember { mutableStateOf("") }

    // Vai buscar os dados ao Django assim que o ecrã abre!
    LaunchedEffect(username) {
        RetrofitClient.instance.getUserProfile(username).enqueue(object : Callback<UserProfileResponse> {
            override fun onResponse(call: Call<UserProfileResponse>, response: Response<UserProfileResponse>) {
                isLoading = false
                if (response.isSuccessful && response.body()?.ok == true) {
                    val data = response.body()!!
                    nome = data.first_name ?: ""
                    apelido = data.last_name ?: ""
                    email = data.email ?: username
                    telemovel = data.phone_number ?: ""
                }
            }
            override fun onFailure(call: Call<UserProfileResponse>, t: Throwable) {
                isLoading = false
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
                        .border(2.dp, colorCyan.copy(alpha = 0.3f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = colorCyan, modifier = Modifier.size(40.dp))
                }

                Spacer(modifier = Modifier.height(8.dp))
                val titulo = if (nome.isNotEmpty()) "Conta do $nome" else "Conta do ${username.substringBefore("@")}"
                Text(titulo, fontSize = 20.sp, fontWeight = FontWeight.Black, color = colorPrimaryDark)
                Text(email, fontSize = 14.sp, color = Color(0xFF7AAFC8))

                Spacer(modifier = Modifier.height(32.dp))

                // Campos de Texto
                CustomTextField(label = "Nome", value = nome, onValueChange = { nome = it })
                CustomTextField(label = "Apelido", value = apelido, onValueChange = { apelido = it })
                CustomTextField(label = "Email", value = email, onValueChange = { email = it })
                CustomTextField(label = "Número de Telemóvel", value = telemovel, onValueChange = { telemovel = it })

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

                // Dicas da Password
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                    Text("• Pelo menos 8 caracteres", fontSize = 11.sp, color = Color(0xFF94B8CC))
                    Text("• Pelo menos 1 letra maiúscula", fontSize = 11.sp, color = Color(0xFF94B8CC))
                    Text("• Pelo menos 1 letra minúscula", fontSize = 11.sp, color = Color(0xFF94B8CC))
                    Text("• Pelo menos 1 número", fontSize = 11.sp, color = Color(0xFF94B8CC))
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Botão Guardar Alterações
                Button(
                    onClick = { /* Lógica de guardar vem depois! */ },
                    colors = ButtonDefaults.buttonColors(containerColor = colorCyan),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    Text("Guardar Alterações", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun CustomTextField(label: String, value: String, onValueChange: (String) -> Unit) {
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