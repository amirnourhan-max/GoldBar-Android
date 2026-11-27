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

    fun evaluate(context: Context, snapshot: MarketSnapshot) {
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
            val value = snapshot.quoteFor(rule.asset).value ?: return@forEachIndexed
            val hit = if (rule.above) value >= rule.target else value <= rule.target
            val cooledDown = now - rule.lastTriggeredAt > 30L * 60L * 1000L
            if (hit && cooledDown) {
                val text = Assets.label(rule.asset) + " = " + value.toString()
                val notification = NotificationCompat.Builder(context, CHANNEL)
                    .setSmallIcon(com.amirnourhan.zarpulse.R.drawable.ic_launcher_foreground)
                    .setContentTitle("Zar Pulse • هشدار قیمت")
                    .setContentText(text)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .build()
                manager.notify(rule.id.hashCode(), notification)
                rules[index] = rule.copy(lastTriggeredAt = now)
            }
        }
        store.save(rules)
    }
}
