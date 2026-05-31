@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)

package com.smartclothesline.esntendalapp.ui.screens

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartclothesline.esntendalapp.bluetooth.Esp32BleManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class PairingStep { SEARCHING, FOUND, CONFIG, SUCCESS }

@Composable
fun PairDeviceScreen(
    onNavigateBack: () -> Unit,
    // Alterado: Agora devolve Nome, Serial Number e Pairing Code para fazer o POST no Django
    onPairingComplete: (String, String, String) -> Unit
) {
    val context = LocalContext.current
    val bleManager = remember { Esp32BleManager(context) }

    var currentStep by remember { mutableStateOf(PairingStep.SEARCHING) }
    var foundDevice by remember { mutableStateOf<BluetoothDevice?>(null) }

    // Variáveis que vão viajar para o Django
    var finalDeviceName by remember { mutableStateOf("Estendal Varanda") }
    var finalSerialNumber by remember { mutableStateOf("") }
    var finalPairingCode by remember { mutableStateOf("") }

    val colorPrimaryDark = Color(0xFF1A5B93)
    val colorCyan = Color(0xFF00C2E0)
    val colorBackground = Color(0xFFF2FBFF)

    // ==========================================
    // SISTEMA DE PERMISSÕES DO ANDROID
    // ==========================================
    val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
        val allGranted = perms.values.all { it }
        if (allGranted) {
            // Se o utilizador deu permissão, arranca o radar do Bluetooth!
            bleManager.scanForDevice(
                onDeviceFound = { device ->
                    foundDevice = device
                    currentStep = PairingStep.FOUND // Encontrou! Muda de ecrã.
                },
                onScanFailed = {
                    Toast.makeText(context, "Nenhum estendal encontrado. Tenta de novo.", Toast.LENGTH_LONG).show()
                    onNavigateBack() // Volta para trás se falhar
                }
            )
        } else {
            Toast.makeText(context, "Permissões de Bluetooth negadas!", Toast.LENGTH_LONG).show()
            onNavigateBack()
        }
    }

    // Pede as permissões mal este ecrã abre
    LaunchedEffect(Unit) {
        permissionLauncher.launch(permissions)
    }

    // Limpa o Bluetooth quando saímos do ecrã
    DisposableEffect(Unit) {
        onDispose { bleManager.disconnect() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Adicionar Estendal", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colorPrimaryDark) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Voltar", tint = colorPrimaryDark) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colorBackground)
            )
        },
        containerColor = colorBackground
    ) { innerPadding ->
        AnimatedContent(
            targetState = currentStep,
            transitionSpec = { fadeIn(tween(500)) + slideInHorizontally { it } togetherWith fadeOut(tween(500)) + slideOutHorizontally { -it } },
            modifier = Modifier.padding(innerPadding).fillMaxSize(),
            label = "PairingAnimation"
        ) { step ->
            when (step) {
                PairingStep.SEARCHING -> SearchingView(colorPrimaryDark, colorCyan)

                PairingStep.FOUND -> DeviceFoundView(colorPrimaryDark, colorCyan, foundDevice?.name ?: "Estendal_ESP32") {
                    // Quando clica em "Ligar", a App conecta-se ao ESP32 e avança para a Pass
                    foundDevice?.let { device ->
                        Toast.makeText(context, "A ligar ao estendal...", Toast.LENGTH_SHORT).show()
                        bleManager.connectToDevice(
                            device = device,
                            onConnected = { currentStep = PairingStep.CONFIG },
                            onFail = {
                                Toast.makeText(context, "A ligação falhou. Estás perto?", Toast.LENGTH_LONG).show()
                                currentStep = PairingStep.SEARCHING
                            }
                        )
                    }
                }

                PairingStep.CONFIG -> ConfigWifiView(colorPrimaryDark, colorCyan, finalDeviceName) { nome, wifi, pass, serial, paircode ->
                    finalDeviceName = nome
                    finalSerialNumber = serial
                    finalPairingCode = paircode

                    // 1º Envia a net para o ESP32 por Bluetooth
                    bleManager.sendWifiCredentials(
                        ssid = wifi,
                        pass = pass,
                        onSuccess = { currentStep = PairingStep.SUCCESS },
                        onFail = { Toast.makeText(context, "Erro a enviar dados ao estendal.", Toast.LENGTH_SHORT).show() }
                    )
                }

                PairingStep.SUCCESS -> SuccessView(colorPrimaryDark, colorCyan) {
                    bleManager.disconnect()
                    // 2º Passa a bola para a frente para a App avisar o Django!
                    onPairingComplete(finalDeviceName, finalSerialNumber, finalPairingCode)
                }
            }
        }
    }
}

// ==========================================
// OS TEUS ECRÃS VISUAIS (IGUAIS AO ORIGINAL)
// ==========================================

@Composable
fun SearchingView(colorPrimaryDark: Color, colorCyan: Color) {
    val infiniteTransition = rememberInfiniteTransition()
    val pulseScale by infiniteTransition.animateFloat(initialValue = 1f, targetValue = 2.5f, animationSpec = infiniteRepeatable(tween(1500, easing = LinearOutSlowInEasing), RepeatMode.Restart), label = "")
    val pulseAlpha by infiniteTransition.animateFloat(initialValue = 0.5f, targetValue = 0f, animationSpec = infiniteRepeatable(tween(1500, easing = LinearOutSlowInEasing), RepeatMode.Restart), label = "")

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(200.dp)) {
            Box(modifier = Modifier.size(80.dp).scale(pulseScale).background(colorCyan.copy(alpha = pulseAlpha), CircleShape))
            Box(modifier = Modifier.size(80.dp).background(colorCyan, CircleShape).shadow(8.dp, CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.BluetoothSearching, contentDescription = null, tint = Color.White, modifier = Modifier.size(40.dp)) }
        }
        Spacer(modifier = Modifier.height(40.dp))
        Text("A procurar estendais...", fontSize = 20.sp, fontWeight = FontWeight.Black, color = colorPrimaryDark)
        Text("Certifica-te que o estendal está ligado e perto do telemóvel.", fontSize = 14.sp, color = Color(0xFF7AAFC8), textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 32.dp, vertical = 8.dp))
    }
}

@Composable
fun DeviceFoundView(colorPrimaryDark: Color, colorCyan: Color, deviceName: String, onNext: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(modifier = Modifier.size(100.dp).background(Color(0xFFE5FAFD), CircleShape).border(2.dp, colorCyan.copy(alpha = 0.3f), CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Checkroom, contentDescription = null, tint = colorCyan, modifier = Modifier.size(50.dp)) }
        Spacer(modifier = Modifier.height(32.dp))
        Text("Estendal Encontrado!", fontSize = 22.sp, fontWeight = FontWeight.Black, color = colorPrimaryDark)
        Spacer(modifier = Modifier.height(24.dp))
        Row(modifier = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(16.dp)).border(1.dp, colorCyan, RoundedCornerShape(16.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.BluetoothConnected, contentDescription = null, tint = colorCyan)
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(deviceName, fontWeight = FontWeight.Bold, color = colorPrimaryDark)
                Text("Pronto a configurar", fontSize = 12.sp, color = Color(0xFF7AAFC8))
            }
        }
        Spacer(modifier = Modifier.height(40.dp))
        Button(onClick = onNext, colors = ButtonDefaults.buttonColors(containerColor = colorCyan), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(56.dp).shadow(8.dp, RoundedCornerShape(16.dp), spotColor = colorCyan)) { Text("Ligar ao Dispositivo", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold) }
    }
}

@Composable
fun ConfigWifiView(
    colorPrimaryDark: Color,
    colorCyan: Color,
    initialName: String,
    onSave: (String, String, String, String, String) -> Unit // Agora recebe 5 coisas!
) {
    var deviceName by remember { mutableStateOf(initialName) }
    var serialNumber by remember { mutableStateOf("") }
    var pairingCode by remember { mutableStateOf("") }
    var wifiName by remember { mutableStateOf("") }
    var wifiPassword by remember { mutableStateOf("") }

    var showPassword by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState())) {
        Text("Configurar Estendal", fontSize = 24.sp, fontWeight = FontWeight.Black, color = colorPrimaryDark)
        Text("Liga o estendal à internet e regista-o na tua conta.", fontSize = 14.sp, color = Color(0xFF7AAFC8), modifier = Modifier.padding(top = 8.dp, bottom = 24.dp))

        // DADOS DO ESTENDAL (Para o Django)
        Text("NOME DO DISPOSITIVO", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94B8CC), modifier = Modifier.padding(bottom = 8.dp))
        OutlinedTextField(value = deviceName, onValueChange = { deviceName = it }, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), shape = RoundedCornerShape(12.dp), colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Color(0xFFE2E8F0), focusedBorderColor = colorCyan))

        Text("NÚMERO DE SÉRIE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94B8CC), modifier = Modifier.padding(bottom = 8.dp))
        OutlinedTextField(value = serialNumber, onValueChange = { serialNumber = it }, placeholder = { Text("Ex: SCL-1234") }, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), shape = RoundedCornerShape(12.dp), colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Color(0xFFE2E8F0), focusedBorderColor = colorCyan))

        Text("CÓDIGO DE EMPARELHAMENTO", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94B8CC), modifier = Modifier.padding(bottom = 8.dp))
        OutlinedTextField(value = pairingCode, onValueChange = { pairingCode = it }, placeholder = { Text("Ex: 1234") }, modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp), shape = RoundedCornerShape(12.dp), colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Color(0xFFE2E8F0), focusedBorderColor = colorCyan))

        Divider(color = Color(0xFFE2E8F0), thickness = 1.dp, modifier = Modifier.padding(bottom = 24.dp))

        // DADOS DA INTERNET (Para o ESP32)
        Text("REDE WI-FI (2.4GHz)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94B8CC), modifier = Modifier.padding(bottom = 8.dp))
        OutlinedTextField(value = wifiName, onValueChange = { wifiName = it }, placeholder = { Text("Ex: MEO-12345") }, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), shape = RoundedCornerShape(12.dp), colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Color(0xFFE2E8F0), focusedBorderColor = colorCyan))

        Text("PALAVRA-PASSE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94B8CC), modifier = Modifier.padding(bottom = 8.dp))
        OutlinedTextField(value = wifiPassword, onValueChange = { wifiPassword = it }, placeholder = { Text("Senha do Wi-Fi") }, visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(), trailingIcon = { IconButton(onClick = { showPassword = !showPassword }) { Icon(if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = null, tint = Color(0xFF94B8CC)) } }, modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp), shape = RoundedCornerShape(12.dp), colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Color(0xFFE2E8F0), focusedBorderColor = colorCyan))

        Button(
            onClick = {
                isSaving = true
                onSave(deviceName, wifiName, wifiPassword, serialNumber, pairingCode)
            },
            // Só deixa clicar se TUDO estiver preenchido
            enabled = !isSaving && wifiName.isNotEmpty() && wifiPassword.isNotEmpty() && serialNumber.isNotEmpty() && pairingCode.isNotEmpty(),
            colors = ButtonDefaults.buttonColors(containerColor = colorPrimaryDark), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(56.dp).shadow(4.dp, RoundedCornerShape(16.dp))) {
            if (isSaving) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp) else Text("Registar e Ligar", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
fun SuccessView(colorPrimaryDark: Color, colorCyan: Color, onComplete: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(modifier = Modifier.size(120.dp).background(Color(0xFFE5FAFD), CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colorCyan, modifier = Modifier.size(80.dp)) }
        Spacer(modifier = Modifier.height(32.dp))
        Text("Tudo Pronto!", fontSize = 26.sp, fontWeight = FontWeight.Black, color = colorPrimaryDark)
        Text("O teu Estendal Inteligente recebeu os dados e vai ligar-se à Internet.", fontSize = 15.sp, color = Color(0xFF7AAFC8), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp, bottom = 40.dp, start = 16.dp, end = 16.dp))
        Button(onClick = onComplete, colors = ButtonDefaults.buttonColors(containerColor = colorCyan), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(56.dp).shadow(8.dp, RoundedCornerShape(16.dp), spotColor = colorCyan)) { Text("Ir para o Dashboard", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold) }
    }
}