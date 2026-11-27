package com.amirnourhan.zarpulse.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amirnourhan.zarpulse.data.*
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ZarPulseApp() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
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

        Scaffold(
            containerColor = Bg,
            bottomBar = { ZarBottomNav(tab) { tab = it } }
        ) { padding ->
            when (tab) {
                0 -> MarketScreen(snapshot, loading, sourceStore.hasAnyActiveSource(), ::refresh, padding)
                1 -> ChartScreen(padding)
                2 -> AlertsScreen(snapshot, padding)
                3 -> CalculatorScreen(snapshot, padding)
                else -> SettingsScreen(onChanged = { snapshot = MarketStore(context).load() }, padding = padding)
            }
        }
    }
}

@Composable
private fun MarketScreen(
    snapshot: MarketSnapshot,
    loading: Boolean,
    hasSource: Boolean,
    onRefresh: () -> Unit,
    padding: PaddingValues
) {
    LazyColumn(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Bg, Bg2)))
            .padding(padding)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenHeader("بازار", "نمای لحظه‌ای بازار طلا، ارز و سکه", live = hasSource && snapshot.updatedAt > 0) }

        if (!hasSource) {
            item {
                PremiumCard(accent = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBubble(Icons.Rounded.LinkOff, Red)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("هیچ منبع فعالی وجود ندارد", color = TextMain, fontWeight = FontWeight.Black, fontSize = 18.sp)
                            Text("از تنظیمات یک منبع فعال یا منبع جدید اضافه کن.", color = Muted, fontSize = 12.sp)
                        }
                    }
                }
            }
        } else {
            item { HeroMarketCard(snapshot.abshodeh, snapshot.updatedAt, loading, onRefresh) }

            items(
                listOf(Assets.GOLD18, Assets.GRAM, Assets.COIN_CASH, Assets.USD, Assets.EUR, Assets.USDT, Assets.OUNCE).chunked(2)
            ) { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { asset -> MarketTile(snapshot.quoteFor(asset), Modifier.weight(1f)) }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        item { Spacer(Modifier.height(4.dp)) }
    }
}

@Composable
private fun HeroMarketCard(q: Quote, updatedAt: Long, loading: Boolean, onRefresh: () -> Unit) {
    PremiumCard(accent = true) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                IconBubble(Icons.Rounded.Paid, Gold)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(q.label.ifBlank { "آبشده" }, color = TextMain, fontWeight = FontWeight.Black, fontSize = 19.sp)
                    Text(q.source.ifBlank { "در انتظار داده" }, color = Muted, fontSize = 11.sp)
                }
            }
            IconButton(onClick = onRefresh) {
                if (loading) CircularProgressIndicator(Modifier.size(19.dp), color = Gold, strokeWidth = 2.dp)
                else Icon(Icons.Rounded.Refresh, null, tint = Gold)
            }
        }

        Text(formatValue(q.value), color = TextMain, fontWeight = FontWeight.Black, fontSize = 36.sp)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            InfoPill(
                if (q.direction > 0) "صعودی" else if (q.direction < 0) "نزولی" else "بدون تغییر",
                color = if (q.direction > 0) Green else if (q.direction < 0) Red else Gold,
                icon = if (q.direction > 0) Icons.Rounded.NorthEast else if (q.direction < 0) Icons.Rounded.SouthEast else Icons.Rounded.HorizontalRule
            )
            Spacer(Modifier.weight(1f))
            val t = if (updatedAt > 0) SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(updatedAt)) else "—"
            Text("آخرین بروزرسانی  $t", color = Muted, fontSize = 10.sp)
        }

        Box(
            Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, if (q.direction < 0) Red else Green, Gold, Color.Transparent)
                    ),
                    RoundedCornerShape(999.dp)
                )
        )
    }
}

@Composable
private fun MarketTile(q: Quote, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = Color.Transparent,
        shape = RoundedCornerShape(23.dp),
        border = BorderStroke(1.dp, Stroke)
    ) {
        Column(
            Modifier
                .background(Brush.verticalGradient(listOf(SurfaceLift.copy(alpha=.7f), SurfaceDeep)))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconBubble(
                    when (q.label) {
                        "دلار", "یورو", "تتر" -> Icons.Rounded.AttachMoney
                        "اونس" -> Icons.Rounded.Public
                        "سکه نقدی", "سکه حواله" -> Icons.Rounded.MonetizationOn
                        else -> Icons.Rounded.Diamond
                    },
                    if (q.direction < 0) Red else Gold
                )
                Spacer(Modifier.weight(1f))
                if (q.direction != 0) {
                    Icon(
                        if (q.direction > 0) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                        null,
                        tint = if (q.direction > 0) Green else Red,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Text(q.label, color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text(formatValue(q.value), color = TextMain, fontWeight = FontWeight.Black, fontSize = 20.sp, maxLines = 1)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(q.source.ifBlank { "بدون داده" }, color = Muted, fontSize = 9.sp, modifier = Modifier.weight(1f))
                Box(Modifier.size(6.dp).background(if (q.value != null) Green else Muted, RoundedCornerShape(999.dp)))
            }
        }
    }
}

private fun formatValue(v: Long?): String = v?.let { NumberFormat.getNumberInstance(Locale.US).format(it) } ?: "—"
