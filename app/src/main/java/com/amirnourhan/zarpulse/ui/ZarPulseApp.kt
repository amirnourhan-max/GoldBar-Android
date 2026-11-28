package com.amirnourhan.zarpulse.ui
import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.amirnourhan.zarpulse.data.*
import kotlinx.coroutines.*

@Composable fun ZarPulseApp() { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, LocalContentColor provides TextMain) {
 val context=LocalContext.current;val s=remember { SourceStore(context) };val store=remember { MarketStore(context) };var revision by remember { mutableIntStateOf(0) };var loading by remember { mutableStateOf(false) };var tab by rememberSaveable { mutableIntStateOf(0) };val scope=rememberCoroutineScope()
 DisposableEffect(Unit) { val listener=SharedPreferences.OnSharedPreferenceChangeListener { _,_->revision++ };val prefs=listOf("source_settings","market_cache").map { context.getSharedPreferences(it,0) };prefs.forEach { it.registerOnSharedPreferenceChangeListener(listener) };onDispose { prefs.forEach { it.unregisterOnSharedPreferenceChangeListener(listener) } } }
 LaunchedEffect(Unit) { while(true) { delay(15000);revision++ } }
 val snapshot=remember(revision) { store.visible(s) }
 fun refresh() { if(loading) return;scope.launch { loading=true;try { MarketRepository(context).refresh() } catch(e:CancellationException) { throw e } catch(e:Exception) { s.refreshError="دریافت انجام نشد؛ منابع را بررسی کنید." } finally { loading=false;revision++ } } }
 Scaffold(containerColor=Bg,bottomBar={ZarBottomNav(tab){tab=it}}) { p->when(tab) { 0->MarketScreen(snapshot,loading,s.hasAnyActiveSource(),::refresh,p);1->ChartScreen(p);2->AlertsScreen(snapshot,p);3->CalculatorScreen(snapshot,p);else->SettingsScreen({revision++},p) } }
} }
