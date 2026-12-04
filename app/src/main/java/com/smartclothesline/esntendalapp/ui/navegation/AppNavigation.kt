package com.smartclothesline.esntendalapp.ui.navigation

import android.net.Uri
import androidx.compose.runtime.*
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.smartclothesline.esntendalapp.api.TokenManager
import com.smartclothesline.esntendalapp.ui.screens.*

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    // Esta variável guarda o nome de quem fez login
    var usernameGlobal by remember { mutableStateOf("") }
    var rackIdGlobal by remember { mutableStateOf<Int?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current

    NavHost(navController = navController, startDestination = "login") {

        composable("login") {
            LoginScreen(
                onNavigateToRegister = { navController.navigate("register") },
                onNavigateToDashboard = { userLogado ->
                    usernameGlobal = userLogado
                    navController.navigate("dashboard") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }

        composable("register") {
            RegisterScreen(
                onNavigateToLogin = { navController.navigate("login") }
            )
        }

        composable("dashboard") {
            DashboardScreen(
                username = usernameGlobal,
                initialRackId = rackIdGlobal,
                onActiveRackChanged = { newRackId ->
                    rackIdGlobal = newRackId
                },
                onNavigateToPairing = {
                    navController.navigate("pairing")
                },
                onNavigateToSettings = {
                    navController.navigate("settings") { popUpTo("dashboard") { inclusive = false } }
                },
                onNavigateToHistory = {
                    navController.navigate("history") { popUpTo("dashboard") { inclusive = false } }
                },
                onNavigateToDeviceSettings = { nomeDoEstendal ->
                    val nomeSeguro = Uri.encode(nomeDoEstendal)
                    navController.navigate("device_settings/$nomeSeguro")
                }
            )
        }


        composable("pairing") {
            PairDeviceScreen(
                username = usernameGlobal,
                onNavigateBack = { navController.popBackStack() },
                onPairingSuccess = {
                    navController.navigate("dashboard") {
                        popUpTo("dashboard") { inclusive = true }

                    }

                }
            )
        }

        composable("history") {
            HistoryScreen(
                username = usernameGlobal,
                rackId = rackIdGlobal,
                onNavigateToHome = {
                    navController.navigate("dashboard") { popUpTo("dashboard") { inclusive = false } }
                },
                onNavigateToSettings = { navController.navigate("settings") }
            )
        }

        composable("settings") {
            SettingsScreen(
                username = usernameGlobal,
                onNavigateToHome = {
                    navController.navigate("dashboard") { popUpTo("dashboard") { inclusive = false } }
                },
                onNavigateToHistory = {
                    navController.navigate("history") { popUpTo("dashboard") { inclusive = false } }
                },
                onNavigateToProfile = {
                    navController.navigate("profile")
                },
                onNavigateToDeviceSettings = { nomeDoEstendal ->
                    val nomeSeguro = Uri.encode(nomeDoEstendal)
                    navController.navigate("device_settings/$nomeSeguro")
                },
                onLogout = {
                    // End the session locally: the token must not survive a logout.
                    TokenManager.clearToken()
                    usernameGlobal = ""
                    rackIdGlobal = null
                    navController.navigate("login") { popUpTo(0) }
                }
            )
        }

        composable("device_settings/{deviceName}") { backStackEntry ->
            val nomeSeguro = backStackEntry.arguments?.getString("deviceName") ?: "Estendal"
            val nomeReal = Uri.decode(nomeSeguro)

            DeviceSettingsScreen(
                currentUser = usernameGlobal,
                currentDeviceName = nomeReal,
                currentWifiName = "A tua Rede",
                onNavigateBack = { navController.popBackStack() },

                // MUDAR O NOME
                onNameChanged = { novoNome ->
                    val request = com.smartclothesline.esntendalapp.api.RenameDeviceRequest(
                        nome_antigo = nomeReal,
                        novo_nome = novoNome
                    )
                    com.smartclothesline.esntendalapp.api.RetrofitClient.instance.renameDevice(request)
                        .enqueue(object : retrofit2.Callback<com.smartclothesline.esntendalapp.api.GenericResponse> {
                            override fun onResponse(call: retrofit2.Call<com.smartclothesline.esntendalapp.api.GenericResponse>, response: retrofit2.Response<com.smartclothesline.esntendalapp.api.GenericResponse>) {
                                if (response.isSuccessful && response.body()?.ok == true) {
                                    android.widget.Toast.makeText(context, "Nome updated com sucesso!", android.widget.Toast.LENGTH_SHORT).show()
                                } else {
                                    android.widget.Toast.makeText(context, "Erro ao atualizar nome na BD.", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                            override fun onFailure(call: retrofit2.Call<com.smartclothesline.esntendalapp.api.GenericResponse>, t: Throwable) {
                                android.widget.Toast.makeText(context, "Falha de ligação à internet.", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        })
                },

                // REMOVER O ESTENDAL
                onDeviceRemoved = {
                    navController.navigate("dashboard") {
                        popUpTo("dashboard") { inclusive = true }
                    }
                },


                onChangeWifi = {
                    android.widget.Toast.makeText(context, "Funcionalidade brevemente disponível.", android.widget.Toast.LENGTH_SHORT).show()
                },


                onNavigateToSharedMembers = { nomeDoEstendal ->
                    val nomeSeguroParaRota = Uri.encode(nomeDoEstendal)
                    navController.navigate("shared_members/$nomeSeguroParaRota")
                }
            )
        }

        // === NOVA ROTA DOS CONVIDADOS ===
        composable("shared_members/{deviceName}") { backStackEntry ->
            val nomeSeguro = backStackEntry.arguments?.getString("deviceName") ?: "Estendal"
            val nomeReal = Uri.decode(nomeSeguro)

            SharedMembersScreen(
                deviceName = nomeReal,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable("profile") {
            ProfileScreen(
                username = usernameGlobal,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}