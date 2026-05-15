@file:OptIn(ExperimentalMaterial3Api::class)
package com.smartclothesline.esntendalapp.ui.screens

import android.util.Log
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartclothesline.esntendalapp.R
import com.smartclothesline.esntendalapp.api.*
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

data class SensorData(
    val icon: ImageVector,
    val label: String,
    val value: String,
    val sub: String,
    val iconColor: Color,
    val bgColor: Color
)

@Composable
fun DashboardScreen(
    username: String, // Recebemos o E-mail ou Nome real
    onNavigateToPairing: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToDeviceSettings: (String) -> Unit = {},
    onNavigateToHistory: () -> Unit = {}
) {
    var isToggling by remember { mutableStateOf(false) }
    var showDeviceMenu by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // --- ESTADOS DA API ---
    var hasDevice by remember { mutableStateOf(false) }
    var meusEstendais by remember { mutableStateOf<List<EstendalResumo>>(emptyList()) }
    var deviceName by remember { mutableStateOf("A carregar...") }
    var isEstendalOpen by remember { mutableStateOf(false) }
    var sensorMap by remember { mutableStateOf<Map<String, String>?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    // IGUAL AO HISTORY E SETTINGS: Chama o getDeviceState(username)
    LaunchedEffect(username) {
        RetrofitClient.instance.getDeviceState(username).enqueue(object : Callback<DashboardResponse> {
            override fun onResponse(call: Call<DashboardResponse>, response: Response<DashboardResponse>) {
                isLoading = false
                if (response.isSuccessful && response.body()?.ok == true) {
                    val data = response.body()!!
                    Log.d("TESTE_API", "SUCESSO! O Django mandou: $data")

                    hasDevice = data.has_device
                    if (hasDevice) {
                        deviceName = data.device_name ?: "Meu Estendal"
                        isEstendalOpen = data.is_open

                        meusEstendais = data.lista_estendais ?: emptyList()

                        sensorMap = mapOf(
                            "temp" to (data.sensors?.get("temp") ?: "--°C"),
                            "hum" to (data.sensors?.get("hum") ?: "--%"),
                            "rain" to (data.sensors?.get("rain") ?: "--")
                        )
                    }
                } else {
                    Log.e("TESTE_API", "ERRO NO SERVIDOR: Código ${response.code()}")
                }
            }
            override fun onFailure(call: Call<DashboardResponse>, t: Throwable) {
                isLoading = false
                Log.e("TESTE_API", "FALHOU A NET: ${t.localizedMessage}")
            }
        })
    }

    val colorPrimaryDark = Color(0xFF1A5B93)
    val colorBackground = Color(0xFFF2FBFF)

    val sensors = listOf(
        SensorData(Icons.Rounded.Thermostat, "Temperatura", sensorMap?.get("temp") ?: "--°C", "Exterior", Color(0xFF00C2E0), Color(0xFFE5FAFD)),
        SensorData(Icons.Rounded.WaterDrop, "Humidade", sensorMap?.get("hum") ?: "--%", "Relativa", Color(0xFF1A5B93), Color(0xFFE8F0F6)),
        SensorData(Icons.Rounded.CloudQueue, "Estado", sensorMap?.get("rain") ?: "--", "Chuva", Color(0xFF0099B8), Color(0xFFE5F5F8))
    )

    Scaffold(
        bottomBar = { CustomBottomBar(
            currentTab = "home",
            onHistoryClick = onNavigateToHistory,
            onSettingsClick = onNavigateToSettings) },
        containerColor = colorBackground,
        modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState())) {

            HeaderSection(hasDevice = hasDevice, deviceName = deviceName, onDeviceClick = { showDeviceMenu = true })

            if (isLoading) {
                Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFF00C2E0))
                }
            } else if (!hasDevice) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.size(120.dp).background(Color(0xFFE5FAFD), CircleShape).border(2.dp, Color(0xFF00C2E0).copy(alpha = 0.2f), CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.WifiTethering, contentDescription = null, tint = Color(0xFF00C2E0), modifier = Modifier.size(50.dp)) }
                    Spacer(modifier = Modifier.height(32.dp))
                    Text("Nenhum Estendal", fontSize = 22.sp, fontWeight = FontWeight.Black, color = colorPrimaryDark)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Ainda não tens nenhum Estendal Inteligente configurado. Adiciona o teu primeiro dispositivo.", fontSize = 14.sp, color = Color(0xFF7AAFC8), textAlign = TextAlign.Center, lineHeight = 20.sp, modifier = Modifier.padding(horizontal = 16.dp))
                    Spacer(modifier = Modifier.height(40.dp))
                    Button(onClick = { showDeviceMenu = false; onNavigateToPairing() }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C2E0)), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(56.dp).shadow(8.dp, RoundedCornerShape(16.dp), spotColor = Color(0x4D00C2E0))) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Adicionar Estendal", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    }
                }
            } else {
                Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                    Spacer(modifier = Modifier.height(16.dp))
                    StatusCard(isOpen = isEstendalOpen)
                    Spacer(modifier = Modifier.height(20.dp))

                    // --- LÓGICA DE CONTROLO HTTP LIMPA ---
                    ControlSection(isOpen = isEstendalOpen, loading = isToggling) { open ->
                        isToggling = true
                        val actionCommand = if (open) "open" else "close"

                        // Forçamos o ID do estendal do Chico já que a API antiga não devolve
                        val request = ControlRequest(
                            serial_number = "SCL-1235",
                            action = actionCommand,
                            hash = "12345"
                        )

                        RetrofitClient.instance.controlDevice(request).enqueue(object : Callback<ControlResponse> {
                            override fun onResponse(call: Call<ControlResponse>, response: Response<ControlResponse>) {
                                isToggling = false
                                if (response.isSuccessful && response.body()?.ok == true) {
                                    isEstendalOpen = open
                                } else {
                                    println("Falha no servidor. Erro: ${response.code()}")
                                }
                            }

                            override fun onFailure(call: Call<ControlResponse>, t: Throwable) {
                                isToggling = false
                                println("Erro de Rede: ${t.localizedMessage}")
                            }
                        })
                    }
                    // ------------------------------------

                    Spacer(modifier = Modifier.height(28.dp))
                    Text("Sensores em Tempo Real", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = colorPrimaryDark, modifier = Modifier.padding(bottom = 16.dp))
                    val rows = sensors.chunked(3)
                    rows.forEach { rowSensors -> Row(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) { rowSensors.forEach { sensor -> SensorCard(sensor, modifier = Modifier.weight(1f)) } } }
                    Spacer(modifier = Modifier.height(12.dp))
                    AutoModeCard()
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    if (showDeviceMenu) {
        ModalBottomSheet(onDismissRequest = { showDeviceMenu = false }, sheetState = sheetState, containerColor = Color.White, dragHandle = { BottomSheetDefaults.DragHandle(color = Color(0xFFD9E2E8)) }) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 40.dp)) {
                Text("Os Meus Estendais", fontSize = 20.sp, fontWeight = FontWeight.Black, color = colorPrimaryDark)
                Spacer(modifier = Modifier.height(20.dp))

                if (hasDevice) {
                    // O FOR-EACH VAI DESENHAR TODOS OS ESTENDAIS QUE O DJANGO MANDOU!
                    meusEstendais.forEach { estendal ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (estendal.nome == deviceName) Color(0xFFF2FBFF) else Color.White)
                                .border(1.dp, if (estendal.nome == deviceName) Color(0xFF00C2E0) else Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                                .clickable {
                                    showDeviceMenu = false
                                    // Aqui mais tarde podes mudar de estendal!
                                }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(40.dp).background(Color.White, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Checkroom, contentDescription = null, tint = Color(0xFF00C2E0))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(estendal.nome, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = colorPrimaryDark)
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                                    Box(modifier = Modifier.size(6.dp).background(Color(0xFF00C2E0), CircleShape))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Online", fontSize = 12.sp, color = Color(0xFF7AAFC8), fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Icon(Icons.Rounded.Settings, contentDescription = "Definições", tint = Color(0xFF00C2E0), modifier = Modifier.clickable { onNavigateToDeviceSettings(estendal.nome) })
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }

                Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp)).clickable { showDeviceMenu = false; onNavigateToPairing() }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(40.dp).background(Color(0xFFF0F5F9), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, contentDescription = null, tint = colorPrimaryDark) }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Adicionar Novo Estendal", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = colorPrimaryDark)
                }
            }
        }
    }
}

@Composable
fun HeaderSection(hasDevice: Boolean, deviceName: String, onDeviceClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp).systemBarsPadding(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Row(modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable { onDeviceClick() }.padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(46.dp).background(Color.White, RoundedCornerShape(14.dp)).shadow(elevation = 4.dp, shape = RoundedCornerShape(14.dp), spotColor = Color(0x1A00C2E0)), contentAlignment = Alignment.Center) { Image(painter = painterResource(id = R.drawable.logo), contentDescription = null, modifier = Modifier.size(28.dp), contentScale = ContentScale.Fit) }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (hasDevice) deviceName else "Adicionar Estendal", fontWeight = FontWeight.Black, fontSize = 17.sp, color = Color(0xFF1A5B93))
                    Icon(Icons.Rounded.KeyboardArrowDown, null, modifier = Modifier.size(18.dp), tint = Color(0xFF7AAFC8))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (hasDevice) { Box(modifier = Modifier.size(6.dp).background(Color(0xFF00C2E0), CircleShape)); Spacer(modifier = Modifier.width(4.dp)); Text("Online", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF00C2E0)); Text(" · 2min atrás", fontSize = 12.sp, color = Color(0xFF94B8CC)) }
                    else { Box(modifier = Modifier.size(6.dp).background(Color(0xFF94B8CC), CircleShape)); Spacer(modifier = Modifier.width(4.dp)); Text("Nenhum dispositivo ligado", fontSize = 12.sp, color = Color(0xFF94B8CC)) }
                }
            }
        }
        Box(modifier = Modifier.size(46.dp).background(Color.White, RoundedCornerShape(14.dp)).shadow(elevation = 2.dp, shape = RoundedCornerShape(14.dp), spotColor = Color(0x1A1A5B93)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.NotificationsNone, null, tint = Color(0xFF1A5B93), modifier = Modifier.size(22.dp)); Box(modifier = Modifier.size(8.dp).align(Alignment.TopEnd).padding(top = 10.dp, end = 10.dp).background(Color(0xFF00C2E0), CircleShape)) }
    }
}

@Composable fun StatusCard(isOpen: Boolean) { val colorOpen = Color(0xFF00C2E0); val colorClosed = Color(0xFF1A5B93); Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(defaultElevation = 6.dp), modifier = Modifier.fillMaxWidth()) { Column(modifier = Modifier.padding(24.dp)) { Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Column { Text("ESTADO ACTUAL", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF94B8CC), letterSpacing = 0.5.sp); Text(if (isOpen) "Aberto" else "Fechado", fontSize = 36.sp, fontWeight = FontWeight.Black, color = if (isOpen) colorOpen else colorClosed, modifier = Modifier.padding(top = 2.dp)) }; Box(modifier = Modifier.size(80.dp).background(if (isOpen) colorOpen else colorClosed, RoundedCornerShape(24.dp)).shadow(elevation = if (isOpen) 16.dp else 8.dp, shape = RoundedCornerShape(24.dp), spotColor = if (isOpen) colorOpen else colorClosed), contentAlignment = Alignment.Center) { Icon(imageVector = if (isOpen) Icons.Rounded.Checkroom else Icons.Rounded.AllInbox, contentDescription = null, tint = Color.White, modifier = Modifier.size(44.dp)) } }; Spacer(modifier = Modifier.height(24.dp)); HorizontalDivider(color = Color(0xFFF0F5F9), thickness = 1.dp); Spacer(modifier = Modifier.height(16.dp)); Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { InfoPill("Última acção", "Hoje, 09:30", Color(0xFF1A5B93)); Box(modifier = Modifier.width(1.dp).height(30.dp).background(Color(0xFFF0F5F9))); InfoPill("Modo", "Automático", Color(0xFF00C2E0)); Box(modifier = Modifier.width(1.dp).height(30.dp).background(Color(0xFFF0F5F9))); InfoPill("Bateria", "87%", Color(0xFF1A5B93)) } } } }
@Composable fun InfoPill(label: String, value: String, valueColor: Color) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(label, fontSize = 11.sp, color = Color(0xFF94B8CC), fontWeight = FontWeight.SemiBold); Text(value, fontSize = 13.sp, fontWeight = FontWeight.Black, color = valueColor, modifier = Modifier.padding(top = 4.dp)) } }
@Composable fun ControlSection(isOpen: Boolean, loading: Boolean, onToggle: (Boolean) -> Unit) { Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(defaultElevation = 4.dp), modifier = Modifier.fillMaxWidth()) { Column(modifier = Modifier.padding(20.dp)) { Text("CONTROLO MANUAL", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF94B8CC), letterSpacing = 0.5.sp, modifier = Modifier.padding(bottom = 16.dp)); Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { ControlButton("Abrir", Icons.Rounded.KeyboardArrowUp, isOpen, loading && !isOpen, Color(0xFF00C2E0), { onToggle(true) }, Modifier.weight(1f)); ControlButton("Fechar", Icons.Rounded.KeyboardArrowDown, !isOpen, loading && isOpen, Color(0xFF1A5B93), { onToggle(false) }, Modifier.weight(1f)) } } } }
@Composable fun ControlButton(text: String, icon: ImageVector, isActive: Boolean, loading: Boolean, activeColor: Color, onClick: () -> Unit, modifier: Modifier) { val containerColor = if (isActive) activeColor else Color.White; val contentColor = if (isActive) Color.White else Color(0xFF1A5B93); val borderModifier = if (!isActive) Modifier.border(1.dp, Color(0xFFE2E8F0), CircleShape) else Modifier; Box(modifier = modifier.height(52.dp).then(borderModifier).clip(CircleShape).background(containerColor).clickable(enabled = !isActive && !loading) { onClick() }, contentAlignment = Alignment.Center) { if (loading) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.5.dp) else Row(verticalAlignment = Alignment.CenterVertically) { Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(22.dp)); Spacer(modifier = Modifier.width(6.dp)); Text(text, color = contentColor, fontSize = 15.sp, fontWeight = FontWeight.Black) } } }
@Composable fun SensorCard(sensor: SensorData, modifier: Modifier) { Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp), modifier = modifier) { Column(modifier = Modifier.padding(16.dp)) { Box(modifier = Modifier.size(38.dp).background(sensor.bgColor, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Icon(sensor.icon, null, tint = sensor.iconColor, modifier = Modifier.size(20.dp)) }; Spacer(modifier = Modifier.height(12.dp)); Text(sensor.value, fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color(0xFF1A5B93)); Text(sensor.label, fontSize = 11.sp, color = Color(0xFF94B8CC), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 2.dp)); Text(sensor.sub, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = sensor.iconColor, modifier = Modifier.padding(top = 2.dp)) } } }
@Composable fun AutoModeCard() { Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(defaultElevation = 3.dp), modifier = Modifier.fillMaxWidth()) { Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) { Column(modifier = Modifier.weight(1f)) { Text("Modo Automático", fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color(0xFF1A5B93)); Text("O sistema fecha automaticamente ao detectar chuva ou humidade elevada.", fontSize = 12.sp, color = Color(0xFF94B8CC), lineHeight = 16.sp, modifier = Modifier.padding(top = 6.dp, end = 12.dp)) }; Switch(checked = true, onCheckedChange = {}, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF00C2E0), uncheckedBorderColor = Color.Transparent)) } } }

@Composable
fun CustomBottomBar(
    currentTab: String,
    onHomeClick: () -> Unit = {},
    onHistoryClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {}
) {
    NavigationBar(containerColor = Color.White, tonalElevation = 16.dp, modifier = Modifier.shadow(16.dp)) {
        NavigationBarItem(
            selected = currentTab == "home",
            onClick = onHomeClick,
            icon = { Icon(Icons.Rounded.GridView, contentDescription = "Início") },
            label = { Text("Início", fontWeight = FontWeight.Bold) },
            colors = NavigationBarItemDefaults.colors(selectedIconColor = Color(0xFF00C2E0), selectedTextColor = Color(0xFF00C2E0), indicatorColor = Color(0xFFE5FAFD), unselectedIconColor = Color(0xFF94B8CC), unselectedTextColor = Color(0xFF94B8CC))
        )
        NavigationBarItem(
            selected = currentTab == "history",
            onClick = onHistoryClick,
            icon = { Icon(Icons.Rounded.BarChart, contentDescription = "Histórico") },
            label = { Text("Histórico", fontWeight = FontWeight.SemiBold) },
            colors = NavigationBarItemDefaults.colors(selectedIconColor = Color(0xFF00C2E0), selectedTextColor = Color(0xFF00C2E0), indicatorColor = Color(0xFFE5FAFD), unselectedIconColor = Color(0xFF94B8CC), unselectedTextColor = Color(0xFF94B8CC))
        )
        NavigationBarItem(
            selected = currentTab == "settings",
            onClick = onSettingsClick,
            icon = { Icon(Icons.Rounded.Settings, contentDescription = "Definições") },
            label = { Text("Definições", fontWeight = FontWeight.SemiBold) },
            colors = NavigationBarItemDefaults.colors(selectedIconColor = Color(0xFF00C2E0), selectedTextColor = Color(0xFF00C2E0), indicatorColor = Color(0xFFE5FAFD), unselectedIconColor = Color(0xFF94B8CC), unselectedTextColor = Color(0xFF94B8CC))
        )
    }
}