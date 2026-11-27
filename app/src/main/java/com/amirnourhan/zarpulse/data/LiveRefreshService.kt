package com.amirnourhan.zarpulse.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class LiveRefreshService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var loop: Job? = null

    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("live_refresh", "بروزرسانی زنده", NotificationManager.IMPORTANCE_LOW))
        startForeground(731, NotificationCompat.Builder(this, "live_refresh")
            .setSmallIcon(com.amirnourhan.zarpulse.R.drawable.ic_launcher_foreground)
            .setContentTitle("ZAR PULSE")
            .setContentText("بروزرسانی زنده قیمت‌ها فعال است")
            .setOngoing(true).build())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        loop?.cancel()
        loop = scope.launch {
            while (isActive) {
                val settings = SourceStore(this@LiveRefreshService)
                if (!settings.hasAnyActiveSource() || settings.refreshMode == "MANUAL") break
                runCatching { MarketRepository(this@LiveRefreshService).refresh() }
                delay(settings.refreshSeconds * 1000L)
            }
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        loop?.cancel()
        stopSelf()
    }

    override fun onDestroy() { loop?.cancel(); scope.cancel(); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
}
