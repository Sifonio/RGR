package com.example.rgr.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kpi.energymonitor.data.local.EnergyAlert
import com.kpi.energymonitor.data.local.EnergyReading
import com.kpi.energymonitor.ui.viewmodel.EnergyUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    uiState: EnergyUiState,
    onSyncClick: () -> Unit,
    onSimulateClick: () -> Unit,
    onDismissError: () -> Unit
) {
    val latest = uiState.readings.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Мониторинг энергосистемы",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        if (uiState.errorMessage != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = uiState.errorMessage,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismissError) {
                            Text("OK")
                        }
                    }
                }
            }
        }

        item {
            PowerGauge(
                powerKw = latest?.power ?: 0.0,
                maxPowerKw = uiState.maxPowerThresholdKw
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricCard(
                    title = "Напряжение",
                    value = String.format(Locale.US, "%.1f В", latest?.voltage ?: 0.0),
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Ток",
                    value = String.format(Locale.US, "%.2f А", latest?.current ?: 0.0),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricCard(
                    title = "Частота",
                    value = String.format(Locale.US, "%.2f Гц", latest?.frequency ?: 50.0),
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "cos(phi)",
                    value = String.format(Locale.US, "%.2f", latest?.powerFactor ?: 0.0),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            PowerChart(readings = uiState.readings.take(20).reversed())
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSimulateClick,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Симуляция датчика")
                }
                OutlinedButton(
                    onClick = onSyncClick,
                    enabled = !uiState.isLoading,
                    modifier = Modifier.weight(1f)
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.height(18.dp))
                    } else {
                        Text("Запрос REST API")
                    }
                }
            }
        }
    }
}

@Composable
fun PowerGauge(powerKw: Double, maxPowerKw: Double) {
    val ratio = (powerKw / maxPowerKw.coerceAtLeast(1.0)).coerceIn(0.0, 1.0).toFloat()
    val gaugeColor = if (powerKw > maxPowerKw) Color(0xFFD32F2F) else Color(0xFF2E7D32)

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "Активная мощность", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(12.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                val diameter = size.height * 1.6f
                val topLeft = Offset((size.width - diameter) / 2f, 10f)
                val arcSize = Size(diameter, diameter)

                drawArc(
                    color = Color.LightGray.copy(alpha = 0.4f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 24f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = gaugeColor,
                    startAngle = 180f,
                    sweepAngle = 180f * ratio,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 24f, cap = StrokeCap.Round)
                )
            }
            Text(
                text = String.format(Locale.US, "%.2f кВт / %.1f кВт", powerKw, maxPowerKw),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = gaugeColor
            )
        }
    }
}

@Composable
fun PowerChart(readings: List<EnergyReading>) {
    val lineColor = MaterialTheme.colorScheme.primary
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = "График нагрузки (последние 20 точек)", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            if (readings.size < 2) {
                Text(
                    text = "Добавьте минимум 2 измерения для построения графика",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    val maxP = readings.maxOf { it.power }.coerceAtLeast(1.0)
                    val stepX = size.width / (readings.size - 1)
                    val path = Path()

                    readings.forEachIndexed { index, item ->
                        val x = index * stepX
                        val y = size.height - ((item.power / maxP) * size.height).toFloat()
                        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }

                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(width = 6f, cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}

@Composable
fun MetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = title, style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun HistoryScreen(
    uiState: EnergyUiState,
    onAddManual: (Double, Double, Double, Double) -> Unit,
    onClearHistory: () -> Unit
) {
    var voltageInput by remember { mutableStateOf("228.0") }
    var currentInput by remember { mutableStateOf("12.5") }
    val dateFormat = remember { SimpleDateFormat("HH:mm:ss dd.MM", Locale.getDefault()) }

    val avgPower = uiState.readings.map { it.power }.average().takeIf { !it.isNaN() } ?: 0.0
    val maxPower = uiState.readings.maxOfOrNull { it.power } ?: 0.0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("История и аналитика", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "Записей: %d | Средняя: %.2f кВт | Пик: %.2f кВт",
                            uiState.readings.size, avgPower, maxPower
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = voltageInput,
                            onValueChange = { voltageInput = it },
                            label = { Text("U (В)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = currentInput,
                            onValueChange = { currentInput = it },
                            label = { Text("I (А)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val v = voltageInput.toDoubleOrNull() ?: return@Button
                                val c = currentInput.toDoubleOrNull() ?: return@Button
                                onAddManual(v, c, 50.0, 0.95)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Добавить замер")
                        }
                        OutlinedButton(onClick = onClearHistory) {
                            Text("Очистить")
                        }
                    }
                }
            }
        }

        items(uiState.readings, key = { it.id }) { item ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = String.format(Locale.US, "%.2f кВт (%s)", item.power, item.source),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "%.1f В | %.2f А | %.2f Гц",
                                item.voltage, item.current, item.frequency
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text(
                        text = dateFormat.format(Date(item.timestamp)),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
fun AlertsScreen(
    alerts: List<EnergyAlert>,
    onAcknowledge: (Long) -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("HH:mm:ss dd.MM", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Журнал аномалий", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        if (alerts.isEmpty()) {
            item {
                Text("Активных аварийных событий нет. Система работает в штатном режиме.")
            }
        }

        items(alerts, key = { it.id }) { alert ->
            val containerColor = if (alert.severity == "CRITICAL") {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = containerColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = alert.severity, fontWeight = FontWeight.Bold)
                        Text(text = alert.message)
                        Text(
                            text = dateFormat.format(Date(alert.timestamp)),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    TextButton(onClick = { onAcknowledge(alert.id) }) {
                        Text("Квитировать")
                    }
                }
            }
        }
    }
}

@Composable
fun CalculatorScreen(
    uiState: EnergyUiState,
    onThresholdChange: (Double) -> Unit,
    onCalculateCost: (Double, Double) -> Unit
) {
    var hoursText by remember { mutableStateOf("24") }
    var tariffText by remember { mutableStateOf(uiState.tariffPerKwh.toString()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Расчет тарифа и пороги", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = String.format(Locale.US, "Порог аварии по мощности: %.1f кВт", uiState.maxPowerThresholdKw),
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = uiState.maxPowerThresholdKw.toFloat(),
                    onValueChange = { onThresholdChange(it.toDouble()) },
                    valueRange = 1f..15f
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Прогноз стоимости электроэнергии", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = hoursText,
                    onValueChange = { hoursText = it },
                    label = { Text("Период работы (часов)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = tariffText,
                    onValueChange = { tariffText = it },
                    label = { Text("Тариф (грн / кВт*ч)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Button(
                    onClick = {
                        val h = hoursText.toDoubleOrNull() ?: 0.0
                        val t = tariffText.toDoubleOrNull() ?: 0.0
                        onCalculateCost(h, t)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Рассчитать")
                }
                Text(
                    text = String.format(Locale.US, "Оценочная стоимость: %.2f грн", uiState.estimatedCost),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}