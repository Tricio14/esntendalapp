@file:OptIn(ExperimentalMaterial3Api::class)

package com.smartclothesline.esntendalapp.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartclothesline.esntendalapp.api.* // <-- NECESSÁRIO
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

data class HistoryEvent(val time: String, val type: String, val desc: String, val icon: ImageVector, val color: Color, val bg: Color)

@Composable
fun HistoryScreen(
    username: String, // <-- AGORA RECEBE O NOME!
    onNavigateToHome: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    var activeTab by remember { mutableStateOf("24h") }

    // --- ESTADOS DA API ---
    var hasDevice by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var currentTempText by remember { mutableStateOf("--°C") }
    var currentHumidText by remember { mutableStateOf("--%") }

    // --- LIGAÇÃO AO DJANGO ---
    LaunchedEffect(username) {
        RetrofitClient.instance.getDeviceState(username).enqueue(object : Callback<DashboardResponse> {
            override fun onResponse(call: Call<DashboardResponse>, response: Response<DashboardResponse>) {
                isLoading = false
                if (response.isSuccessful && response.body()?.ok == true) {
                    val data = response.body()!!
                    hasDevice = data.has_device
                    if (hasDevice && data.sensors != null) {
                        currentTempText = data.sensors["temp"] ?: "--°C"
                        currentHumidText = data.sensors["hum"] ?: "--%"
                    }
                }
            }
            override fun onFailure(call: Call<DashboardResponse>, t: Throwable) {
                isLoading = false
            }
        })
    }

    val colorPrimaryDark = Color(0xFF1A5B93)
    val colorCyan = Color(0xFF00C2E0)
    val colorBackground = Color(0xFFF0FBFF)

    // Dados fictícios para os gráficos (até criarmos a API de histórico real)
    val temp24h = listOf(16f, 15f, 17f, 20f, 24f, 26f, 25f, 22f, 19f)
    val humid24h = listOf(78f, 80f, 75f, 70f, 62f, 58f, 60f, 65f, 72f)
    val temp7d = listOf(14f, 18f, 22f, 19f, 15f, 25f, 28f)
    val humid7d = listOf(85f, 60f, 50f, 75f, 90f, 45f, 40f)
    val temp30d = listOf(10f, 12f, 15f, 18f, 20f, 22f, 25f, 24f, 20f, 15f)
    val humid30d = listOf(90f, 85f, 80f, 70f, 65f, 55f, 50f, 60f, 75f, 85f)

    val events = listOf(
        HistoryEvent("09:30", "Aberto", "Estendal aberto automaticamente", Icons.Rounded.CheckCircle, Color(0xFF00C2E0), Color(0x1700C2E0)),
        HistoryEvent("11:45", "Sensor", "Vento forte detectado (32 km/h)", Icons.Rounded.Air, Color(0xFF1A5B93), Color(0x171A5B93)),
        HistoryEvent("13:15", "Chuva", "Chuva detectada — estendal fechado", Icons.Rounded.CloudQueue, Color(0xFF0099B8), Color(0x170099B8))
    )

    val currentTempData = when(activeTab) { "7d" -> temp7d; "30d" -> temp30d; else -> temp24h }
    val currentHumidData = when(activeTab) { "7d" -> humid7d; "30d" -> humid30d; else -> humid24h }
    val subtitleText = when(activeTab) { "7d" -> "Média 7 dias"; "30d" -> "Média 30 dias"; else -> "Últimas 24 horas" }

    Scaffold(
        topBar = { TopAppBar(title = { Column { Text("Histórico & Análise", fontSize = 18.sp, fontWeight = FontWeight.Black, color = colorPrimaryDark); Text(if (hasDevice) "Dados do sensor" else "Sem estendal configurado", fontSize = 12.sp, color = Color(0xFF7AAFC8)) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White.copy(alpha = 0.9f))) },
        bottomBar = { CustomBottomBar(currentTab = "history", onHomeClick = onNavigateToHome, onSettingsClick = onNavigateToSettings) },
        containerColor = colorBackground
    ) { innerPadding ->

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = colorCyan) }
        } else if (!hasDevice) {
            Column(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Box(modifier = Modifier.size(120.dp).background(Color(0xFFE5FAFD), CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.BarChart, contentDescription = null, tint = colorCyan, modifier = Modifier.size(50.dp)) }
                Spacer(modifier = Modifier.height(24.dp))
                Text("Nenhum Estendal", fontSize = 22.sp, fontWeight = FontWeight.Black, color = colorPrimaryDark)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Adiciona um Estendal Inteligente no ecrã inicial para veres o histórico de temperatura, humidade e atividade.", fontSize = 15.sp, color = Color(0xFF7AAFC8), textAlign = TextAlign.Center, lineHeight = 22.sp)
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()).padding(20.dp)) {
                Row(modifier = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(16.dp)).border(1.dp, colorCyan.copy(alpha = 0.12f), RoundedCornerShape(16.dp)).padding(4.dp)) {
                    listOf("24h" to "Últimas 24h", "7d" to "7 Dias", "30d" to "30 Dias").forEach { (id, label) ->
                        val isSelected = activeTab == id
                        Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (isSelected) colorCyan else Color.Transparent).clickable { activeTab = id }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) { Text(label, fontSize = 13.sp, fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold, color = if (isSelected) Color.White else Color(0xFF7AAFC8)) }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                ChartCard(title = "Temperatura", subtitle = subtitleText, currentValue = currentTempText, icon = Icons.Rounded.Thermostat, iconColor = colorCyan, iconBg = colorCyan.copy(alpha = 0.1f), data = currentTempData, chartColor = colorCyan, stats = listOf("Mínima" to "${currentTempData.minOrNull()?.toInt()}°C", "Máxima" to "${currentTempData.maxOrNull()?.toInt()}°C", "Média" to "${currentTempData.average().toInt()}°C"))
                Spacer(modifier = Modifier.height(20.dp))
                ChartCard(title = "Humidade", subtitle = subtitleText, currentValue = currentHumidText, icon = Icons.Rounded.WaterDrop, iconColor = colorPrimaryDark, iconBg = colorPrimaryDark.copy(alpha = 0.09f), data = currentHumidData, chartColor = colorPrimaryDark, stats = listOf("Mínima" to "${currentHumidData.minOrNull()?.toInt()}%", "Máxima" to "${currentHumidData.maxOrNull()?.toInt()}%", "Média" to "${currentHumidData.average().toInt()}%"))
                Spacer(modifier = Modifier.height(24.dp))
                Text("Eventos Recentes", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = colorPrimaryDark, modifier = Modifier.padding(bottom = 12.dp))
                Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp), modifier = Modifier.fillMaxWidth().border(1.dp, colorCyan.copy(alpha = 0.14f), RoundedCornerShape(24.dp))) {
                    Column {
                        events.forEachIndexed { index, event ->
                            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) { Box(modifier = Modifier.size(36.dp).background(event.bg, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Icon(event.icon, null, tint = event.color, modifier = Modifier.size(18.dp)) }; Spacer(modifier = Modifier.width(12.dp)); Column(modifier = Modifier.weight(1f)) { Box(modifier = Modifier.background(event.color, CircleShape).padding(horizontal = 8.dp, vertical = 2.dp)) { Text(event.type, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White) }; Text(event.desc, fontSize = 13.sp, color = Color(0xFF3A6E8A), lineHeight = 18.sp, modifier = Modifier.padding(top = 4.dp)) }; Text(event.time, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94B8CC)) }
                            if (index < events.size - 1) HorizontalDivider(color = colorCyan.copy(alpha = 0.08f), modifier = Modifier.padding(horizontal = 18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChartCard(title: String, subtitle: String, currentValue: String, icon: ImageVector, iconColor: Color, iconBg: Color, data: List<Float>, chartColor: Color, stats: List<Pair<String, String>>) {
    val animationProgress = remember { Animatable(0f) }
    LaunchedEffect(data) { animationProgress.snapTo(0f); animationProgress.animateTo(targetValue = 1f, animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)) }
    Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(defaultElevation = 4.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFF00C2E0).copy(alpha = 0.14f), RoundedCornerShape(24.dp))) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Row(verticalAlignment = Alignment.CenterVertically) { Box(modifier = Modifier.size(36.dp).background(iconBg, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = iconColor, modifier = Modifier.size(18.dp)) }; Spacer(modifier = Modifier.width(10.dp)); Column { Text(title, fontSize = 14.sp, fontWeight = FontWeight.Black, color = Color(0xFF1A5B93)); Text(subtitle, fontSize = 11.sp, color = Color(0xFF7AAFC8)) } }; Column(horizontalAlignment = Alignment.End) { Text(currentValue, fontSize = 22.sp, fontWeight = FontWeight.Black, color = iconColor); Text("Actual", fontSize = 11.sp, color = Color(0xFF94B8CC)) } }
            Spacer(modifier = Modifier.height(16.dp))
            Box(modifier = Modifier.fillMaxWidth().height(100.dp)) { Canvas(modifier = Modifier.fillMaxSize()) { val maxValue = data.maxOrNull() ?: 1f; val minValue = (data.minOrNull() ?: 0f) * 0.9f; val range = maxValue - minValue; val stepX = size.width / (data.size - 1); val strokePath = Path(); val fillPath = Path(); fillPath.moveTo(0f, size.height)
                data.forEachIndexed { index, value -> val x = index * stepX; val targetY = size.height - ((value - minValue) / range) * size.height; val y = size.height - ((size.height - targetY) * animationProgress.value)
                    if (index == 0) { strokePath.moveTo(x, y); fillPath.lineTo(x, y) } else { strokePath.lineTo(x, y); fillPath.lineTo(x, y) } }
                fillPath.lineTo(size.width, size.height); fillPath.close(); drawPath(path = fillPath, brush = Brush.verticalGradient(colors = listOf(chartColor.copy(alpha = 0.22f), chartColor.copy(alpha = 0.0f)))); drawPath(path = strokePath, color = chartColor.copy(alpha = animationProgress.value), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
            Spacer(modifier = Modifier.height(12.dp)); HorizontalDivider(color = chartColor.copy(alpha = 0.1f)); Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) { stats.forEach { (label, value) -> Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Text(value, fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color(0xFF1A5B93)); Text(label, fontSize = 10.sp, color = Color(0xFF94B8CC)) } } }
        }
    }
}