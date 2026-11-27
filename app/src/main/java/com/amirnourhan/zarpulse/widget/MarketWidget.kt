package com.amirnourhan.zarpulse.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.defaultWeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.amirnourhan.zarpulse.data.Assets
import com.amirnourhan.zarpulse.data.MarketRepository
import com.amirnourhan.zarpulse.data.MarketSnapshot
import com.amirnourhan.zarpulse.data.MarketStore
import com.amirnourhan.zarpulse.data.MarketWorker
import com.amirnourhan.zarpulse.data.SourceStore
import com.amirnourhan.zarpulse.data.quoteFor
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MarketWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            DpSize(180.dp, 105.dp),
            DpSize(320.dp, 145.dp),
            DpSize(320.dp, 205.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = MarketStore(context).load()
        val settings = SourceStore(context)
        provideContent { WidgetContent(snapshot, settings.widgetAssets, settings.aggregationMethod) }
    }

    @Composable
    private fun WidgetContent(snapshot: MarketSnapshot, selected: List<String>, aggregationMethod: String) {
        val size = LocalSize.current
        val rows = when {
            size.height >= 185.dp -> 4
            size.height >= 135.dp -> 3
            else -> 2
        }
        val bg = ColorProvider(Color(0xFF0D1117))
        val gold = ColorProvider(Color(0xFFE0BD55))
        val primary = ColorProvider(Color(0xFFF5F7FA))
        val muted = ColorProvider(Color(0xFF8D96A5))
        val green = ColorProvider(Color(0xFF4DE39A))
        val red = ColorProvider(Color(0xFFFF7E86))
        val cyan = ColorProvider(Color(0xFF35D6F4))
        val fresh = snapshot.updatedAt > 0 && System.currentTimeMillis() - snapshot.updatedAt < 30L * 60L * 1000L

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(bg)
                .cornerRadius(24.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    "ZAR PULSE",
                    style = TextStyle(color = gold, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                )
                Spacer(GlanceModifier.defaultWeight())
                Text(
                    if (fresh) "● LIVE" else "● CACHE",
                    style = TextStyle(
                        color = if (fresh) green else muted,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                )
                Text(
                    "  ↻",
                    modifier = GlanceModifier
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                        .clickable(actionRunCallback<RefreshAction>()),
                    style = TextStyle(color = primary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                )
            }
            Spacer(GlanceModifier.height(7.dp))

            selected.take(rows).forEach { asset ->
                val q = snapshot.quoteFor(asset)
                QuoteRow(Assets.label(asset), q.value, q.direction, primary, muted, green, red)
            }

            Spacer(GlanceModifier.height(6.dp))
            val footer = if (snapshot.updatedAt > 0) {
                val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(snapshot.updatedAt))
                "آپدیت " + time + " • " + methodLabel(aggregationMethod)
            } else {
                "در حال دریافت نرخ..."
            }
            Text(
                footer,
                style = TextStyle(
                    color = if (snapshot.updatedAt > 0) cyan else muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            )
        }
    }

    private fun methodLabel(method: String): String = when (method.uppercase()) {
        "MEDIAN" -> "میانه"
        "MEAN" -> "میانگین"
        "WEIGHTED" -> "وزنی"
        else -> "هوشمند"
    }

    @Composable
    private fun QuoteRow(
        label: String,
        value: Long?,
        direction: Int,
        primary: ColorProvider,
        muted: ColorProvider,
        green: ColorProvider,
        red: ColorProvider
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().padding(vertical = 3.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(label, style = TextStyle(color = muted, fontSize = 13.sp, fontWeight = FontWeight.Medium))
            Spacer(GlanceModifier.defaultWeight())
            if (direction != 0) {
                Text(
                    if (direction > 0) "▲ " else "▼ ",
                    style = TextStyle(
                        color = if (direction > 0) green else red,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            val number = value?.let { NumberFormat.getNumberInstance(Locale.US).format(it) } ?: "—"
            Text(
                number,
                style = TextStyle(
                    color = if (value != null) primary else muted,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (value != null) 16.sp else 12.sp
                )
            )
        }
    }
}

class MarketWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MarketWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        MarketWorker.schedule(context)
        MarketWorker.refreshNow(context)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        MarketWorker.refreshNow(context)
    }
}

class RefreshAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        MarketRepository(context).refresh()
    }
}
