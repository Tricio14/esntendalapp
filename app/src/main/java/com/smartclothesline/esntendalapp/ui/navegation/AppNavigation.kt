package com.smartclothesline.esntendalapp.ui.navigation

import androidx.compose.runtime.*
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.smartclothesline.esntendalapp.ui.screens.*
import com.smartclothesline.esntendalapp.ui.screens.SettingsScreen

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    // --- AS NOSSAS VARIÁVEIS GLOBAIS (AS MEMÓRIAS) ---
    var hasDeviceGlobal by remember { mutableStateOf(false) }
    var deviceNameGlobal by remember { mutableStateOf("Estendal Varanda") }
    var wifiNameGlobal by remember { mutableStateOf("Desconhecida") } // <-- Nova memória para o Wi-Fi!

    NavHost(navController = navController, startDestination = "login") {

        composable("login") {
            LoginScreen(
                onNavigateToRegister = { navController.navigate("register") },
                onNavigateToForgotPassword = { navController.navigate("forgot_password") },
                onNavigateToDashboard = {
                    navController.navigate("dashboard") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }

        composable("register") {
            RegisterScreen(onNavigateToLogin = { navController.popBackStack() })
        }

        composable("forgot_password") {
            ForgotPasswordScreen(onNavigateToLogin = { navController.popBackStack() })
        }

        composable(route = "dashboard") {
            DashboardScreen(
                hasDevice = hasDeviceGlobal,
                deviceName = deviceNameGlobal,
                onNavigateToPairing = { navController.navigate("pairing") },
                onNavigateToDeviceSettings = { navController.navigate("device_settings") },
                onNavigateToHistory = { navController.navigate("history") },
                onNavigateToSettings = { navController.navigate("settings") }
            )
        }

        composable(route = "pairing") {
            PairDeviceScreen(
                onNavigateBack = { navController.popBackStack() },
                // Nome E a Rede Wi-Fi
                onPairingComplete = { nomeEscolhido, redeEscolhida ->
                    hasDeviceGlobal = true
                    deviceNameGlobal = nomeEscolhido
                    wifiNameGlobal = redeEscolhida

                    navController.navigate("dashboard") {
                        popUpTo("dashboard") { inclusive = true }
                    }
                }
            )
        }

        composable(route = "device_settings") {
            DeviceSettingsScreen(
                currentDeviceName = deviceNameGlobal,
                currentWifiName = wifiNameGlobal, // <-- Passa a rede para as definições
                onNavigateBack = { navController.popBackStack() },
                onNameChanged = { novoNome -> deviceNameGlobal = novoNome },
                onDeviceRemoved = {
                    hasDeviceGlobal = false
                    navController.popBackStack()
                },
                onChangeWifi = {
                    // O botão "Mudar Rede" manda-te de volta para o emparelhamento!
                    navController.navigate("pairing")
                }
            )
        }

        composable(route = "history") {
            HistoryScreen(
                hasDevice = hasDeviceGlobal, // <-- Agora o Histórico sabe se há estendal!
                onNavigateToHome = {
                    navController.navigate("dashboard") { popUpTo("dashboard") { inclusive = false } }
                },
                onNavigateToSettings = { navController.navigate("settings") }
            )
        }

        composable(route = "settings") {
            SettingsScreen(
                hasDevice = hasDeviceGlobal,     // <-- As Definições sabem se há estendal!
                deviceName = deviceNameGlobal,   // <-- Passa o nome real!
                onNavigateToHome = {
                    navController.navigate("dashboard") { popUpTo("dashboard") { inclusive = false } }
                },
                onNavigateToHistory = {
                    navController.navigate("history") { popUpTo("dashboard") { inclusive = false } }
                },
                onNavigateToDeviceSettings = {   // <-- A ponte para abrir as definições do aparelho!
                    navController.navigate("device_settings")
                },
                onLogout = {
                    navController.navigate("login") { popUpTo(0) }
                }
            )
        }
    }
}