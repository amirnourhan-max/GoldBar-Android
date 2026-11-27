package com.amirnourhan.zarpulse.ui

import android.content.Context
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.amirnourhan.zarpulse.data.Assets
import com.amirnourhan.zarpulse.data.MarketRepository
import com.amirnourhan.zarpulse.data.MarketSnapshot
import com.amirnourhan.zarpulse.data.MarketStore
import com.amirnourhan.zarpulse.data.Quote
import com.amirnourhan.zarpulse.data.quoteFor
import com.amirnourhan.zarpulse.widget.MarketWidgetReceiver
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ZarPulseApp() {
    val context = LocalContext.current
    val repository = remember { MarketRepository(context) }
    var snapshot by remember { mutableStateOf(MarketStore(context).load()) }
    var loading by remember { mutableStateOf(false) }
    var tab by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    fun refresh() {
        scope.launch {
            loading = true
            runCatching { repository.refresh() }.onSuccess { snapshot = it }
            loading = false
        }
    }

    LaunchedEffect(Unit) { refresh() }

    val tabs = listOf("بازار", "نمودار", "هشدار", "محاسبه", "تنظیمات")
    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, title ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = { Text(if (tab == index) "●" else "○") },
                        label = { Text(title, fontSize = 10.sp) }
                    )
                }
            }
        }
    ) { padding ->
        when (tab) {
            0 -> DashboardScreen(context, snapshot, loading, ::refresh, padding)
            1 -> ChartScreen(padding)
            2 -> AlertsScreen(snapshot, padding)
            3 -> CalculatorScreen(snapshot, padding)
            else -> SettingsScreen(onChanged = { refresh() }, padding = padding)
        }
    }
}

@Composable
private fun DashboardScreen(
    context: Context,
    snapshot: MarketSnapshot,
    loading: Boolean,
    onRefresh: () -> Unit,
    padding: PaddingValues
) {
    val scope = rememberCoroutineScope()
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ZAR PULSE", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Black, fontSize = 28.sp)
                    Text("ترمینال شخصی بازار طلا و ارز", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
                if (loading) CircularProgressIndicator(strokeWidth = 3.dp)
            }
        }

        item { HeroCard(snapshot) }

        items(
            listOf(
                Assets.GOLD18, Assets.GRAM, Assets.COIN_CASH, Assets.COIN_HAVALEH,
                Assets.USD, Assets.EUR, Assets.OUNCE, Assets.USDT
            )
        ) { asset ->
            QuoteCard(snapshot.quoteFor(asset))
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRefresh, modifier = Modifier.weight(1f)) { Text("↻ بروزرسانی") }
                Button(
                    onClick = {
                        scope.launch {
                            GlanceAppWidgetManager(context).requestPinGlanceAppWidget(MarketWidgetReceiver::class.java)
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("＋ ویجت") }
            }
        }

        item {
            val time = if (snapshot.updatedAt > 0) {
                SimpleDateFormat("yyyy/MM/dd  HH:mm:ss", Locale.getDefault()).format(Date(snapshot.updatedAt))
            } else "هنوز داده‌ای دریافت نشده"
            Text("آخرین بروزرسانی: " + time, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun HeroCard(snapshot: MarketSnapshot) {
    val q = snapshot.abshodeh
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF171A20))
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("آبشده", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(format(q.value), fontSize = 34.sp, fontWeight = FontWeight.Black)
            Text(
                (if (q.direction > 0) "▲ " else if (q.direction < 0) "▼ " else "• ") + q.source.ifBlank { "در انتظار داده" },
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun QuoteCard(quote: Quote) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(quote.label, fontWeight = FontWeight.SemiBold)
                Text(quote.source.ifBlank { "بدون داده" }, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
            Text(format(quote.value), fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
    }
}

private fun format(value: Long?): String =
    value?.let { NumberFormat.getNumberInstance(Locale.US).format(it) } ?: "—"
