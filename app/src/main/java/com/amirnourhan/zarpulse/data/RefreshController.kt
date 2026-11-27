package com.amirnourhan.zarpulse.data

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.work.WorkManager

object RefreshController {
    fun apply(context: Context) {
        val s = SourceStore(context)
        context.stopService(Intent(context, LiveRefreshService::class.java))
        if (!s.hasAnyActiveSource() || s.refreshMode == "MANUAL") {
            WorkManager.getInstance(context).cancelUniqueWork("zar_pulse_market_refresh")
            return
        }
        if (s.refreshSeconds < 900L) {
            WorkManager.getInstance(context).cancelUniqueWork("zar_pulse_market_refresh")
            runCatching { ContextCompat.startForegroundService(context, Intent(context, LiveRefreshService::class.java)) }
        } else {
            MarketWorker.schedule(context)
        }
    }
}
