package com.amirnourhan.zarpulse

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.amirnourhan.zarpulse.data.MarketWorker
import com.amirnourhan.zarpulse.ui.ZarPulseApp
import com.amirnourhan.zarpulse.ui.theme.ZarPulseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MarketWorker.schedule(this)
        MarketWorker.refreshNow(this)

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 501)
        }

        setContent {
            ZarPulseTheme {
                ZarPulseApp()
            }
        }
    }
}
