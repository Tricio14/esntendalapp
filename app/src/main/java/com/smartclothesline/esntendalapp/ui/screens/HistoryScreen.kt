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
import com.smartclothesline.esntendalapp.api.*
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

data class HistoryEvent(val time: String, val type: String, val desc: String, val icon: ImageVector, val color: Color, val bg: Color)

@Composable
fun HistoryScreen(
    username: String,
    rackId: Int? = null,
    onNavigateToHome: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    var activeTab by remember { mutableStateOf("24h") }

    val colorPrimaryDark = Color(0xFF1A5B93)
    val colorCyan = Color(0xFF00C2E0)
    val colorBackground = Color(0xFFF0FBFF)

    var hasDevice by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }

    var currentTempText by remember { mutableStateOf("--°C") }
    var currentHumidText by remember { mutableStateOf("--%") }

    var tempGraphData by remember { mutableStateOf(listOf(0f)) }
    var humidGraphData by remember { mutableStateOf(listOf(0f)) }
    var eventsList by remember { mutableStateOf<List<HistoryEvent>>(emptyList()) }

    LaunchedEffect(username, rackId) {
        // 1. Busca os dados instantâneos COM O ID DO ESTENDAL
        RetrofitClient.instance.getDeviceState(username, rackId).enqueue(object : Callback<DashboardResponse> {
            override fun onResponse(call: Call<DashboardResponse>, response: Response<DashboardResponse>) {
                if (response.isSuccessful && response.body()?.ok == true) {
                    val data = response.body()!!
                    hasDevice = data.has_device
                    if (data.sensors != null) {
                        // ERRO DA IMAGEM 2 CORRIGIDO AQUI: Lemos do .sensors em vez do .history
                        currentTempText = data.sensors.temp ?: "--°C"
                        currentHumidText = data.sensors.hum ?: "--%"
                    }
                }
            }
            override fun onFailure(call: Call<DashboardResponse>, t: Throwable) {}
        })

        // 2. Busca o histórico COM O ID DO ESTENDAL
        RetrofitClient.instance.getDeviceHistory(username, rackId).enqueue(object : Callback<HistoryResponse> {
            override fun onResponse(call: Call<HistoryResponse>, response: Response<HistoryResponse>) {
                isLoading = false
                if (response.isSuccessful && response.body()?.ok == true) {
                    val data = response.body()!!
                    hasDevice = data.has_device

                    if (data.history != null) {
                        tempGraphData = if (data.history.temp.isNotEmpty()) data.history.temp else listOf(0f)
                        humidGraphData = if (data.history.hum.isNotEmpty()) data.history.hum else listOf(0f)
                    }

                    if (data.events != null) {
                        eventsList = data.events.map { event ->
                            when (event.raw_type) {
                                "rain" -> HistoryEvent(event.time, event.type, event.desc, Icons.Rounded.WaterDrop, colorPrimaryDark, colorPrimaryDark.copy(alpha = 0.1f))
                                "error" -> HistoryEvent(event.time, event.type, event.desc, Icons.Rounded.Warning, Color(0xFFE53935), Color(0xFFE53935).copy(alpha = 0.1f))
                                "weight" -> HistoryEvent(event.time, event.type, event.desc, Icons.Rounded.FitnessCenter, Color(0xFFFF9800), Color(0xFFFF9800).copy(alpha = 0.1f))
                                else -> HistoryEvent(event.time, event.type, event.desc, Icons.Rounded.Settings, colorCyan, colorCyan.copy(alpha = 0.1f))
                            }
                        }
                    }
                }
            }
            override fun onFailure(call: Call<HistoryResponse>, t: Throwable) { isLoading = false }
        })
    }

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
                    listOf("24h" to "Últimas leituras").forEach { (id, label) ->
                        val isSelected = activeTab == id
                        Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (isSelected) colorCyan else Color.Transparent).clickable { activeTab = id }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) { Text(label, fontSize = 13.sp, fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold, color = if (isSelected) Color.White else Color(0xFF7AAFC8)) }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))

                ChartCard(title = "Temperatura", subtitle = "Registos Recentes", currentValue = currentTempText, icon = Icons.Rounded.Thermostat, iconColor = colorCyan, iconBg = colorCyan.copy(alpha = 0.1f), data = tempGraphData, chartColor = colorCyan, stats = listOf("Mínima" to "${tempGraphData.minOrNull()?.toInt() ?: 0}°C", "Máxima" to "${tempGraphData.maxOrNull()?.toInt() ?: 0}°C", "Média" to "${if(tempGraphData.isNotEmpty()) tempGraphData.average().toInt() else 0}°C"))
                Spacer(modifier = Modifier.height(20.dp))

                ChartCard(title = "Humidade", subtitle = "Registos Recentes", currentValue = currentHumidText, icon = Icons.Rounded.WaterDrop, iconColor = colorPrimaryDark, iconBg = colorPrimaryDark.copy(alpha = 0.09f), data = humidGraphData, chartColor = colorPrimaryDark, stats = listOf("Mínima" to "${humidGraphData.minOrNull()?.toInt() ?: 0}%", "Máxima" to "${humidGraphData.maxOrNull()?.toInt() ?: 0}%", "Média" to "${if(humidGraphData.isNotEmpty()) humidGraphData.average().toInt() else 0}%"))
                Spacer(modifier = Modifier.height(24.dp))

                Text("Eventos Recentes", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = colorPrimaryDark, modifier = Modifier.padding(bottom = 12.dp))
                if (eventsList.isEmpty()) {
                    Text("Sem eventos registados.", fontSize = 13.sp, color = Color(0xFF7AAFC8), modifier = Modifier.padding(start = 8.dp))
                } else {
                    Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp), modifier = Modifier.fillMaxWidth().border(1.dp, colorCyan.copy(alpha = 0.14f), RoundedCornerShape(24.dp))) {
                        Column {
                            eventsList.forEachIndexed { index, event ->
                                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) { Box(modifier = Modifier.size(36.dp).background(event.bg, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Icon(event.icon, null, tint = event.color, modifier = Modifier.size(18.dp)) }; Spacer(modifier = Modifier.width(12.dp)); Column(modifier = Modifier.weight(1f)) { Box(modifier = Modifier.background(event.color, CircleShape).padding(horizontal = 8.dp, vertical = 2.dp)) { Text(event.type, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White) }; Text(event.desc, fontSize = 13.sp, color = Color(0xFF3A6E8A), lineHeight = 18.sp, modifier = Modifier.padding(top = 4.dp)) }; Text(event.time, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94B8CC)) }
                                if (index < eventsList.size - 1) HorizontalDivider(color = colorCyan.copy(alpha = 0.08f), modifier = Modifier.padding(horizontal = 18.dp))
                            }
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
            Box(modifier = Modifier.fillMaxWidth().height(100.dp)) { Canvas(modifier = Modifier.fillMaxSize()) { val maxValue = data.maxOrNull() ?: 1f; val minValue = (data.minOrNull() ?: 0f) * 0.9f; val range = if(maxValue - minValue == 0f) 1f else maxValue - minValue; val stepX = size.width / if(data.size > 1) (data.size - 1) else 1; val strokePath = Path(); val fillPath = Path(); fillPath.moveTo(0f, size.height)
                data.forEachIndexed { index, value -> val x = index * stepX; val targetY = size.height - ((value - minValue) / range) * size.height; val y = size.height - ((size.height - targetY) * animationProgress.value)
                    if (index == 0) { strokePath.moveTo(x, y); fillPath.lineTo(x, y) } else { strokePath.lineTo(x, y); fillPath.lineTo(x, y) } }
                fillPath.lineTo(size.width, size.height); fillPath.close(); drawPath(path = fillPath, brush = Brush.verticalGradient(colors = listOf(chartColor.copy(alpha = 0.22f), chartColor.copy(alpha = 0.0f)))); drawPath(path = strokePath, color = chartColor.copy(alpha = animationProgress.value), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
            Spacer(modifier = Modifier.height(12.dp)); HorizontalDivider(color = chartColor.copy(alpha = 0.1f)); Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) { stats.forEach { (label, value) -> Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Text(value, fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color(0xFF1A5B93)); Text(label, fontSize = 10.sp, color = Color(0xFF94B8CC)) } } }
        }
    }
}