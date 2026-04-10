package com.smartclothesline.esntendalapp.ui.navigation

import androidx.compose.runtime.*
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.smartclothesline.esntendalapp.ui.screens.*

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    // --- AS NOSSAS VARIÁVEIS GLOBAIS ---
    var hasDeviceGlobal by remember { mutableStateOf(false) }
    var deviceNameGlobal by remember { mutableStateOf("Estendal Varanda") } // <-- Memória para o nome!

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
                deviceName = deviceNameGlobal, // <-- Passa o nome para o Dashboard
                onNavigateToPairing = { navController.navigate("pairing") }
            )
        }

        composable(route = "pairing") {
            PairDeviceScreen(
                onNavigateBack = { navController.popBackStack() },
                onPairingComplete = { nomeEscolhido -> // <-- Recebe o nome que escreveste
                    hasDeviceGlobal = true
                    deviceNameGlobal = nomeEscolhido // <-- Guarda o nome novo!

                    navController.navigate("dashboard") {
                        popUpTo("dashboard") { inclusive = true }
                    }
                }
            )
        }
    }
}