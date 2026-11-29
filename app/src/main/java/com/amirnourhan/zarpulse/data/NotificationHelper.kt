package com.amirnourhan.zarpulse.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

object NotificationHelper {
    private const val CHANNEL = "price_alerts"

    fun evaluate(context: Context, snapshot: MarketSnapshot,samples:Map<String,List<SourceSample>> = emptyMap()) {
        val store = AlertStore(context)
        val rules = store.load().toMutableList()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "هشدار قیمت", NotificationManager.IMPORTANCE_HIGH)
            )
        }

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val now = System.currentTimeMillis()
        rules.forEachIndexed { index, rule ->
            if (!rule.enabled) return@forEachIndexed
            val q=snapshot.quoteFor(rule.asset);if(q.cached) return@forEachIndexed
            val value=q.value ?: return@forEachIndexed
            val baseline=if(rule.kind=="CHANGE") PriceHistoryDb(context).use { it.baseline(rule.asset,now-rule.minutes*60000L) } else null
            val hit=AlertEvaluator.hit(rule,value,baseline,samples[rule.asset].orEmpty().map { it.value })
            if(!hit&&rule.wasHit) rules[index]=rule.copy(wasHit=false)
            val cooledDown = now - rule.lastTriggeredAt > 30L * 60L * 1000L
            if (hit && !rule.wasHit && cooledDown) {
                val text = Assets.label(rule.asset) + " = " + java.text.NumberFormat.getNumberInstance(java.util.Locale("fa")).format(java.math.BigDecimal.valueOf(value).movePointLeft(q.decimals))+" "+q.unit
                val notification = NotificationCompat.Builder(context, CHANNEL)
                    .setSmallIcon(com.amirnourhan.zarpulse.R.drawable.ic_stat_gold)
                    .setContentTitle("Zar Pulse • هشدار قیمت")
                    .setContentText(text)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setContentIntent(android.app.PendingIntent.getActivity(context,0,android.content.Intent(context,com.amirnourhan.zarpulse.MainActivity::class.java),android.app.PendingIntent.FLAG_IMMUTABLE))
                    .setAutoCancel(true)
                    .build()
                manager.notify(rule.id.hashCode(), notification)
                rules[index] = rule.copy(lastTriggeredAt = now,wasHit=true)
            }
        }
        store.save(rules)
    }
}
