@file:OptIn(ExperimentalMaterial3Api::class)

package com.smartclothesline.esntendalapp.ui.screens

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.smartclothesline.esntendalapp.api.GenericResponse
import com.smartclothesline.esntendalapp.api.PairDeviceRequest
import com.smartclothesline.esntendalapp.api.RetrofitClient
import com.smartclothesline.esntendalapp.bluetooth.Esp32BleManager
import com.smartclothesline.esntendalapp.bluetooth.WifiProvisioning
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

@Composable
fun PairDeviceScreen(
    username: String,
    onNavigateBack: () -> Unit,
    onPairingSuccess: () -> Unit
) {
    val colorPrimaryDark = Color(0xFF1A5B93)
    val colorCyan = Color(0xFF00C2E0)
    val colorBackground = Color(0xFFF0FBFF)
    val context = LocalContext.current

    val bleManager = remember { Esp32BleManager(context) }
    var bleDevice by remember { mutableStateOf<BluetoothDevice?>(null) }

    var isScanning by remember { mutableStateOf(false) }
    var bluetoothError by remember { mutableStateOf(false) }

    val requiredPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    var hasPermissions by remember {
        mutableStateOf(requiredPermissions.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        })
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
        hasPermissions = perms.values.all { it }
        if (hasPermissions) {
            isScanning = true
        } else {
            bluetoothError = true
            Toast.makeText(context, "Precisas de dar permissão para usar o Bluetooth.", Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasPermissions) {
            permissionLauncher.launch(requiredPermissions)
        } else {
            isScanning = true
        }
    }

    var serialNumber by remember { mutableStateOf("") }
    var pairingCode by remember { mutableStateOf("") }
    var deviceName by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("Peso da Régua") }
    var wifiSsid by remember { mutableStateOf("") }
    var wifiPassword by remember { mutableStateOf("") }
    var showWifiPassword by remember { mutableStateOf(false) }

    var isSaving by remember { mutableStateOf(false) }
    var pairingStatus by remember { mutableStateOf("") }

    LaunchedEffect(isScanning, hasPermissions) {
        if (isScanning && hasPermissions) {
            bluetoothError = false
            bleManager.scanForDevice(
                onDeviceFound = { device ->
                    bleDevice = device
                    isScanning = false
                    Toast.makeText(context, "Estendal encontrado via Bluetooth!", Toast.LENGTH_SHORT).show()
                },
                onScanFailed = {
                    isScanning = false
                    bluetoothError = true
                    Toast.makeText(context, "Tempo esgotado ou Bluetooth desligado.", Toast.LENGTH_LONG).show()
                }
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            bleManager.stopScanning()
            bleManager.disconnect()
        }
    }

    val sendToDjangoApi = {
        val request = PairDeviceRequest(
            serial_number = serialNumber,
            pairing_code = pairingCode,
            name = deviceName,
            location = location,
            username = username
        )

        RetrofitClient.instance.pairDevice(request).enqueue(object : Callback<GenericResponse> {
            override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                isSaving = false
                if (response.isSuccessful && response.body()?.ok == true) {
                    Toast.makeText(context, "Estendal configurado com sucesso!", Toast.LENGTH_SHORT).show()
                    bleManager.disconnect()
                    onPairingSuccess() // <--- SÓ AQUI É QUE A APP AVANÇA DE ECRÃ!
                } else {
                    Toast.makeText(context, "Erro: ${response.body()?.error}", Toast.LENGTH_LONG).show()
                    bleManager.disconnect()
                }
            }
            override fun onFailure(call: Call<GenericResponse>, t: Throwable) {
                isSaving = false
                bleManager.disconnect()
                Toast.makeText(context, "Erro de servidor Django.", Toast.LENGTH_SHORT).show()
            }
        })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Adicionar Estendal", fontSize = 18.sp, fontWeight = FontWeight.Black, color = colorPrimaryDark) },
                navigationIcon = {
                    IconButton(onClick = { onNavigateBack() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = colorPrimaryDark) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colorBackground)
            )
        },
        containerColor = colorBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            if (bleDevice == null) {
                Spacer(modifier = Modifier.height(40.dp))

                Icon(
                    imageVector = if (bluetoothError) Icons.Rounded.Warning else Icons.AutoMirrored.Rounded.BluetoothSearching,
                    contentDescription = null,
                    tint = if (bluetoothError) Color(0xFFE53935) else colorCyan,
                    modifier = Modifier.size(80.dp)
                )
                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = if (bluetoothError) "Falha no Bluetooth" else "A procurar Estendal...",
                    fontSize = 20.sp, fontWeight = FontWeight.Black, color = colorPrimaryDark
                )
                Text(
                    text = if (bluetoothError) "Garante que o Bluetooth está ligado e deste as permissões necessárias." else "Garante que o estendal está ligado à corrente e perto do telemóvel.",
                    fontSize = 14.sp, color = Color(0xFF7AAFC8), textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp, bottom = 40.dp)
                )

                if (isScanning) {
                    CircularProgressIndicator(color = colorCyan)
                } else if (bluetoothError) {
                    Button(
                        onClick = {
                            if (!hasPermissions) {
                                permissionLauncher.launch(requiredPermissions)
                            } else {
                                isScanning = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colorCyan),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(56.dp)
                    ) {
                        Text("Tentar Novamente", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            } else {

                Text(
                    text = "Estendal Encontrado!",
                    fontSize = 20.sp, fontWeight = FontWeight.Black, color = colorPrimaryDark,
                    modifier = Modifier.align(Alignment.Start)
                )
                Text("Insere os dados de rede para concluir o provisionamento.", fontSize = 14.sp, color = Color(0xFF7AAFC8), modifier = Modifier.align(Alignment.Start).padding(bottom = 24.dp))

                OutlinedTextField(
                    value = serialNumber, onValueChange = { serialNumber = it },
                    label = { Text("Número de Série do Estendal") },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colorCyan, unfocusedContainerColor = Color.White, focusedContainerColor = Color.White)
                )

                OutlinedTextField(
                    value = pairingCode, onValueChange = { pairingCode = it },
                    label = { Text("Código de Emparelhamento") },
                    placeholder = { Text("Ex: 1234") },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colorCyan, unfocusedContainerColor = Color.White, focusedContainerColor = Color.White)
                )

                OutlinedTextField(
                    value = deviceName, onValueChange = { deviceName = it },
                    label = { Text("Nome (ex: Estendal Varanda)") },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colorCyan, unfocusedContainerColor = Color.White, focusedContainerColor = Color.White)
                )

                OutlinedTextField(
                    value = location, onValueChange = { location = it },
                    label = { Text("Localidade (para a Meteorologia)") },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colorCyan, unfocusedContainerColor = Color.White, focusedContainerColor = Color.White)
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp), color = Color(0xFFE2E8F0))

                Text("Dados da Rede Wi-Fi", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colorPrimaryDark, modifier = Modifier.align(Alignment.Start).padding(bottom = 16.dp))

                OutlinedTextField(
                    value = wifiSsid, onValueChange = { wifiSsid = it },
                    label = { Text("Nome do Wi-Fi (SSID)") },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colorCyan, unfocusedContainerColor = Color.White, focusedContainerColor = Color.White)
                )

                OutlinedTextField(
                    value = wifiPassword, onValueChange = { wifiPassword = it },
                    label = { Text("Password do Wi-Fi") },
                    singleLine = true,
                    visualTransformation = if (showWifiPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showWifiPassword = !showWifiPassword }) {
                            Icon(
                                if (showWifiPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showWifiPassword) "Esconder password" else "Mostrar password"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colorCyan, unfocusedContainerColor = Color.White, focusedContainerColor = Color.White)
                )

                Button(
                    onClick = {

                        if (wifiSsid.isBlank() || wifiPassword.isBlank() || serialNumber.isBlank() || pairingCode.isBlank()) {
                            Toast.makeText(context, "Preenche o Serial Number, o Código de Emparelhamento, o SSID e a Password.", Toast.LENGTH_LONG).show()
                            return@Button
                        }
                        WifiProvisioning.validate(wifiSsid, wifiPassword)?.let { problem ->
                            Toast.makeText(context, problem, Toast.LENGTH_LONG).show()
                            return@Button
                        }
                        val device = bleDevice
                        if (device == null) {
                            Toast.makeText(context, "Estendal não encontrado. Volta a procurar via Bluetooth.", Toast.LENGTH_LONG).show()
                            return@Button
                        }

                        isSaving = true
                        pairingStatus = "A enviar dados para o estendal..."


                        bleManager.connectToDevice(
                            device = device,
                            onConnected = {
                                pairingStatus = "A aguardar confirmação do estendal..."

                                bleManager.sendWifiCredentials(
                                    ssid = wifiSsid,
                                    pass = wifiPassword,
                                    onSuccess = {
                                        // The device accepted the Wi-Fi credentials: register it on the backend.
                                        pairingStatus = "A registar no servidor..."
                                        sendToDjangoApi()
                                    },
                                    onFail = { errorMessage ->
                                        isSaving = false
                                        bleManager.disconnect()
                                        Toast.makeText(context, "Erro a enviar Bluetooth: $errorMessage", Toast.LENGTH_LONG).show()
                                    }
                                )
                            },
                            onFail = {
                                isSaving = false
                                Toast.makeText(context, "Falha de ligação Bluetooth.", Toast.LENGTH_LONG).show()
                            }
                        )
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = colorCyan, disabledContainerColor = colorCyan),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    if (isSaving) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(pairingStatus, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Text("Concluir Configuração", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    }
                }
            }
        }
    }
}