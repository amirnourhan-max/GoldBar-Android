package com.amirnourhan.zarpulse.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.amirnourhan.zarpulse.data.*
import com.amirnourhan.zarpulse.widget.MarketWidgetReceiver
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ZarPulseApp() {
    CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides LayoutDirection.Rtl) {
        val context = LocalContext.current
        val repo = remember { MarketRepository(context) }
        val sourceStore = remember { SourceStore(context) }
        var snapshot by remember { mutableStateOf(MarketStore(context).load()) }
        var loading by remember { mutableStateOf(false) }
        var tab by remember { mutableIntStateOf(0) }
        val scope = rememberCoroutineScope()

        fun refresh() {
            scope.launch {
                loading = true
                snapshot = runCatching { repo.refresh() }.getOrDefault(MarketStore(context).load())
                loading = false
            }
        }
        LaunchedEffect(Unit) { refresh() }

        val titles = listOf("بازار","نمودار","هشدارها","محاسبه","تنظیمات")
        val icons = listOf("▥","⌁","♢","▣","⚙")
        Scaffold(
            containerColor = Bg,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF0B1015)) {
                    titles.forEachIndexed { i, title ->
                        NavigationBarItem(
                            selected = tab == i,
                            onClick = { tab = i },
                            icon = { Text(icons[i], color = if (tab == i) Gold else Muted) },
                            label = { Text(title, color = if (tab == i) Gold else Muted, fontSize = 11.sp) }
                        )
                    }
                }
            }
        ) { padding ->
            when(tab) {
                0 -> MarketScreen(snapshot, loading, sourceStore.hasAnyActiveSource(), ::refresh, padding)
                1 -> ChartScreen(padding)
                2 -> AlertsScreen(snapshot, padding)
                3 -> CalculatorScreen(snapshot, padding)
                else -> SettingsScreen(onChanged = { refresh() }, padding = padding)
            }
        }
    }
}

@Composable
private fun MarketScreen(snapshot: MarketSnapshot, loading: Boolean, hasSource: Boolean, onRefresh: () -> Unit, padding: PaddingValues) {
    LazyColumn(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Bg, Color(0xFF090D11)))).padding(padding).padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ScreenHeader("بازار", "نمای لحظه‌ای بازار طلا، ارز و سکه") }
        if (!hasSource) {
            item {
                GoldCard {
                    SectionTitle("هیچ منبع فعالی وجود ندارد", "!")
                    Text("برای نمایش قیمت، از تنظیمات حداقل یک منبع را فعال یا اضافه کن.", color = Muted)
                }
            }
        } else {
            item { HeroMarketCard(snapshot.abshodeh) }
            items(listOf(Assets.GOLD18,Assets.GRAM,Assets.COIN_CASH,Assets.USD,Assets.EUR,Assets.USDT,Assets.OUNCE).chunked(2)) { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { asset -> QuoteTile(snapshot.quoteFor(asset), Modifier.weight(1f)) }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        item {
            val time = if (snapshot.updatedAt > 0) SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(snapshot.updatedAt)) else "—"
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("آخرین بروزرسانی: " + time, color = Muted, modifier = Modifier.weight(1f), fontSize = 12.sp)
                Button(onClick = onRefresh, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color.Black), shape = RoundedCornerShape(14.dp)) {
                    Text(if (loading) "..." else "↻ بروزرسانی", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun HeroMarketCard(q: Quote) {
    GoldCard {
        SectionTitle(q.label.ifBlank { "آبشده" }, "▰")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(q.source.ifBlank { "در انتظار داده" }, color = Muted, fontSize = 12.sp)
                Text(formatValue(q.value), color = TextMain, fontWeight = FontWeight.Black, fontSize = 36.sp)
                Text(q.unit, color = Muted, fontSize = 13.sp)
            }
            Text(if (q.direction > 0) "▲" else if (q.direction < 0) "▼" else "●",
                color = if (q.direction > 0) Green else if (q.direction < 0) Red else Gold, fontSize = 30.sp)
        }
        Text("▁▂▃▂▅▃▆▇", color = if (q.direction < 0) Red else Green, fontSize = 23.sp)
    }
}

@Composable
private fun QuoteTile(q: Quote, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = SurfaceAlt, shape = RoundedCornerShape(20.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF303843))) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(q.label, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(q.source.ifBlank { "بدون داده" }, color = Muted, fontSize = 10.sp)
            Text(formatValue(q.value), color = TextMain, fontWeight = FontWeight.Black, fontSize = 20.sp)
            Text(if (q.direction > 0) "↗ روند صعودی" else if (q.direction < 0) "↘ روند نزولی" else "• بدون تغییر",
                color = if (q.direction > 0) Green else if (q.direction < 0) Red else Muted, fontSize = 11.sp)
        }
    }
}

private fun formatValue(v: Long?): String = v?.let { NumberFormat.getNumberInstance(Locale.US).format(it) } ?: "—"
