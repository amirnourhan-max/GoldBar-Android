package com.amirnourhan.zarpulse.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.amirnourhan.zarpulse.data.MarketSnapshot
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CalculatorScreen(snapshot: MarketSnapshot, padding: PaddingValues) {
    var weight by remember { mutableStateOf("") }
    var purity by remember { mutableStateOf("18") }
    var price18 by remember { mutableStateOf(snapshot.gold18.value?.toString().orEmpty()) }

    val w = weight.toDoubleOrNull() ?: 0.0
    val p = purity.toDoubleOrNull() ?: 18.0
    val base18 = price18.toDoubleOrNull() ?: 0.0
    val fraction = if (p <= 24.0) p / 24.0 else p / 1000.0
    val pure24Price = if (base18 > 0) base18 / 0.75 else 0.0
    val value = w * fraction * pure24Price
    val equivalent18Weight = if (fraction > 0) w * fraction / 0.75 else 0.0

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Spacer(Modifier.height(12.dp))
            Text("ماشین‌حساب طلا", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        item {
            OutlinedTextField(weight, { weight = it }, label = { Text("وزن (گرم)") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(purity, { purity = it }, label = { Text("عیار؛ مثال 18 یا 750") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(price18, { price18 = it.filter(Char::isDigit) }, label = { Text("قیمت یک گرم طلای ۱۸") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ارزش تقریبی", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatCalc(value), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                    Text("معادل وزن ۱۸ عیار: " + String.format(Locale.US, "%.3f g", equivalent18Weight))
                    Text("محاسبه بدون اجرت، مالیات و سود فروشنده است.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private fun formatCalc(value: Double): String =
    NumberFormat.getNumberInstance(Locale.US).format(value.toLong()) + " تومان"
