package com.smartclothesline.esntendalapp.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.smartclothesline.esntendalapp.ui.screens.ForgotPasswordScreen
import com.smartclothesline.esntendalapp.ui.screens.LoginScreen
import com.smartclothesline.esntendalapp.ui.screens.RegisterScreen

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    // O startDestination diz à app que o primeiro ecrã a abrir é o login
    NavHost(navController = navController, startDestination = "login") {

        //Ecrã de Login
        composable("login") {
            LoginScreen(
                onNavigateToRegister = { navController.navigate("register") },
                onNavigateToForgotPassword = { navController.navigate("forgot_password") } // <-- Rota nova!
            )
        }

        // caminho para o Ecrã de Registo
        composable("register") {
            RegisterScreen(
                onNavigateToLogin = { navController.popBackStack() } // Volta para trás
            )
        }

        composable("forgot_password") {
            ForgotPasswordScreen(
                onNavigateToLogin = { navController.popBackStack() }
            )
        }

    }
}