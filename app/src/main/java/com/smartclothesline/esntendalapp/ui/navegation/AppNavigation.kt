package com.smartclothesline.esntendalapp.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.smartclothesline.esntendalapp.ui.screens.*

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    // Esta variável guarda o nome de quem fez login
    var usernameGlobal by remember { mutableStateOf("") }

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

        composable("history") {
            HistoryScreen(
                username = usernameGlobal,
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
                // ---> AQUI ESTÁ A LIGAÇÃO PARA O PERFIL <---
                onNavigateToProfile = {
                    navController.navigate("profile")
                },
                onNavigateToDeviceSettings = { nomeDoEstendal ->
                    val nomeSeguro = Uri.encode(nomeDoEstendal)
                    navController.navigate("device_settings/$nomeSeguro")
                },
                onLogout = {
                    navController.navigate("login") { popUpTo(0) }
                }
            )
        }

        composable("device_settings/{deviceName}") { backStackEntry ->
            // Apanha o nome codificado da rota e descodifica-o de volta ao normal
            val nomeSeguro = backStackEntry.arguments?.getString("deviceName") ?: "Estendal"
            val nomeReal = Uri.decode(nomeSeguro)

            DeviceSettingsScreen(
                currentDeviceName = nomeReal,
                currentWifiName = "A tua Rede",
                onNavigateBack = { navController.popBackStack() },
                onNameChanged = { /* A fazer na próxima fase */ },
                onDeviceRemoved = { /* A fazer na próxima fase */ },
                onChangeWifi = { /* A fazer na próxima fase */ }
            )
        }

        composable("profile") {
            ProfileScreen(
                username = usernameGlobal, // Passamos o email/user para ele ir buscar os dados
                onNavigateBack = { navController.popBackStack() } // Botão para voltar para trás
            )
        }
    }
}
