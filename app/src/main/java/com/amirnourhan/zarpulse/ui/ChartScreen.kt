package com.amirnourhan.zarpulse.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.amirnourhan.zarpulse.data.Assets
import com.amirnourhan.zarpulse.data.PriceHistoryDb
import com.amirnourhan.zarpulse.data.PricePoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

private data class ChartRange(val label: String, val millis: Long)

@Composable
fun ChartScreen(padding: PaddingValues) {
    val context = LocalContext.current
    val db = remember { PriceHistoryDb(context) }
    var asset by remember { mutableStateOf(Assets.GOLD18) }
    val ranges = listOf(
        ChartRange("1h", 60L * 60L * 1000L),
        ChartRange("6h", 6L * 60L * 60L * 1000L),
        ChartRange("24h", 24L * 60L * 60L * 1000L),
        ChartRange("7d", 7L * 24L * 60L * 60L * 1000L),
        ChartRange("30d", 30L * 24L * 60L * 60L * 1000L)
    )
    var rangeIndex by remember { mutableIntStateOf(2) }
    var points by remember { mutableStateOf(emptyList<PricePoint>()) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(asset, rangeIndex, reload) {
        points = withContext(Dispatchers.IO) {
            db.query(asset, System.currentTimeMillis() - ranges[rangeIndex].millis)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(12.dp))
            Text("نمودار قیمت", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf(Assets.ABSHODEH, Assets.GOLD18, Assets.USD, Assets.COIN_CASH, Assets.USDT, Assets.OUNCE)) { key ->
                    FilterChip(selected = asset == key, onClick = { asset = key }, label = { Text(Assets.label(key)) })
                }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ranges.indices.toList()) { index ->
                    FilterChip(
                        selected = rangeIndex == index,
                        onClick = { rangeIndex = index },
                        label = { Text(ranges[index].label) }
                    )
                }
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(Assets.label(asset), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    if (points.size < 2) {
                        Text("برای این بازه هنوز داده کافی ذخیره نشده است.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(180.dp))
                    } else {
                        PriceLineChart(points)
                        val low = points.minOf { it.value }
                        val high = points.maxOf { it.value }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("کمینه " + formatChart(low))
                            Text("بیشینه " + formatChart(high))
                        }
                    }
                }
            }
        }
        item {
            Button(onClick = { reload++ }, modifier = Modifier.fillMaxWidth()) { Text("بازخوانی نمودار") }
        }
    }
}

@Composable
private fun PriceLineChart(points: List<PricePoint>) {
    val color = MaterialTheme.colorScheme.primary
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(230.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f), RoundedCornerShape(18.dp))
            .padding(10.dp)
    ) {
        val minValue = points.minOf { it.value }.toFloat()
        val maxValue = points.maxOf { it.value }.toFloat()
        val span = max(1f, maxValue - minValue)
        val path = Path()
        points.forEachIndexed { index, point ->
            val x = if (points.size <= 1) 0f else size.width * index / (points.size - 1).toFloat()
            val normalized = (point.value.toFloat() - minValue) / span
            val y = size.height - normalized * size.height
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = color, style = Stroke(width = 4f))
        drawCircle(color = color, radius = 5f, center = Offset(size.width, size.height - ((points.last().value.toFloat() - minValue) / span) * size.height))
    }
}

private fun formatChart(value: Long): String = NumberFormat.getNumberInstance(Locale.US).format(value)
