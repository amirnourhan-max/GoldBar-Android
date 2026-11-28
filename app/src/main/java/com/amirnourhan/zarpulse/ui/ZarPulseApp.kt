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
@Composable private fun MarketScreen(snapshot:MarketSnapshot,loading:Boolean,hasSource:Boolean,onRefresh:()->Unit,p:PaddingValues) {
 LazyColumn(Modifier.fillMaxSize().padding(p).padding(horizontal=14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
  item { ScreenHeader("","",Assets.all.any { snapshot.quoteFor(it).value!=null&&!snapshot.quoteFor(it).cached }) }
  if(!hasSource) item { Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) { Icon(Icons.Rounded.Info,null,tint=Gold,modifier=Modifier.size(15.dp));Text("هیچ منبع فعالی تعریف نشده است",color=Muted,fontSize=11.sp,lineHeight=15.sp) } }
  item { GoldCard { val q=snapshot.abshodeh
   Box(Modifier.fillMaxWidth().heightIn(min=167.dp)) {
    GoldBars(Modifier.align(Alignment.CenterEnd).width(125.dp).height(155.dp))
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
     Row(verticalAlignment=Alignment.CenterVertically) { Icon(assetIcon(Assets.ABSHODEH),null,tint=Gold);Spacer(Modifier.width(7.dp));Text("آبشده",fontSize=20.sp,lineHeight=27.sp,fontWeight=FontWeight.Bold) }
     Text("منبع: ${q.source.ifBlank { "—" }}",color=Muted,fontSize=11.sp,lineHeight=15.sp);Text(priceFmt(q.value,q.decimals),fontSize=34.sp,lineHeight=46.sp,fontWeight=FontWeight.Bold)
     Text("تومان / مثقال",color=Muted,fontSize=12.sp,lineHeight=16.sp);ChangeBadge(q);Text("بروزرسانی ${timeLabel(q.timestamp)}",color=Muted,fontSize=10.sp,lineHeight=14.sp)
    }
    IconButton(onRefresh,Modifier.align(Alignment.TopEnd),enabled=!loading) { if(loading) CircularProgressIndicator(Modifier.size(18.dp),strokeWidth=2.dp) else Icon(Icons.Rounded.Refresh,"بروزرسانی",tint=Gold) }
   }
  } }
  items(listOf(Assets.GOLD18,Assets.GRAM,Assets.COIN_CASH,Assets.USD,Assets.EUR,Assets.USDT).chunked(2)) { pair->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)) { pair.forEach { MarketTile(it,snapshot.quoteFor(it),Modifier.weight(1f)) } } }
  item { MarketTile(Assets.OUNCE,snapshot.ounce,Modifier.fillMaxWidth(),true) }
  item { Row(Modifier.fillMaxWidth().padding(bottom=8.dp),verticalAlignment=Alignment.CenterVertically) { IconButton(onRefresh,enabled=!loading) { Icon(Icons.Rounded.Refresh,"بروزرسانی پایین",tint=Gold) };Text("آخرین دریافت: ${timeLabel(snapshot.updatedAt)}",color=Muted,fontSize=10.sp,lineHeight=14.sp);Spacer(Modifier.weight(1f));Text(if(loading) "در حال دریافت…" else "قیمت‌ها به تومان",color=Gold,fontSize=10.sp,lineHeight=14.sp) } }
 }
}
@Composable private fun MarketTile(a:String,q:Quote,modifier:Modifier=Modifier,wide:Boolean=false) { PremiumCard(modifier) {
 Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) { Icon(assetIcon(a),null,tint=Gold,modifier=Modifier.size(21.dp));Spacer(Modifier.width(6.dp));Text(Assets.label(a),fontSize=14.sp,lineHeight=19.sp,fontWeight=FontWeight.Bold);if(wide) { Spacer(Modifier.weight(1f));Text(priceFmt(q.value,q.decimals),fontSize=23.sp,lineHeight=31.sp,fontWeight=FontWeight.Bold) } }
 if(!wide) Text(priceFmt(q.value,q.decimals),fontSize=22.sp,lineHeight=30.sp,fontWeight=FontWeight.Bold,maxLines=1)
 Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) { Text(if(a==Assets.OUNCE) "دلار / اونس" else "تومان",color=Muted,fontSize=9.sp,lineHeight=12.sp);ChangeBadge(q) }
 Text("منبع: ${q.source.ifBlank { "—" }}",color=Muted,fontSize=10.sp,lineHeight=14.sp,maxLines=1);Text("بروزرسانی ${timeLabel(q.timestamp)}",color=Muted,fontSize=9.sp,lineHeight=12.sp)
} }
@Composable fun ChangeBadge(q:Quote) { if(q.value!=null&&q.cached) InfoPill("Cached",Gold,Icons.Rounded.History) else InfoPill(q.changePercent?.let { String.format(java.util.Locale("fa"),"%+.2f%%",it) } ?: "—",if(q.value==null) Muted else if(q.direction<0) Red else Green,if(q.direction<0) Icons.Rounded.TrendingDown else if(q.direction>0) Icons.Rounded.TrendingUp else Icons.Rounded.HorizontalRule) }
