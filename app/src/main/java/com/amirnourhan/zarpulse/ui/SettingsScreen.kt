package com.amirnourhan.zarpulse.ui
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import com.amirnourhan.zarpulse.data.*
import com.amirnourhan.zarpulse.widget.*
import kotlinx.coroutines.*

@Composable fun SettingsScreen(onChanged:()->Unit,padding:PaddingValues) {
 val context=LocalContext.current;val s=remember { SourceStore(context) };val m=remember { MarketStore(context) };val scope=rememberCoroutineScope()
 var tab by remember { mutableStateOf("SOURCES") };var sources by remember { mutableStateOf(s.loadManualSources()) };var editing by remember { mutableStateOf<SourceConfig?>(null) };var builtin by remember { mutableStateOf("") };var revision by remember { mutableIntStateOf(0) }
 var siteEditor by remember { mutableStateOf(false) };var editingSite by remember { mutableStateOf<SiteSource?>(null) };var sites by remember { mutableStateOf(s.loadSites()) }
 fun changed() { sources=s.loadManualSources();sites=s.loadSites();revision++;RefreshController.apply(context,userInitiated=true);MarketWidget.updateAll(context);onChanged() }
 LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal=14.dp),verticalArrangement=Arrangement.spacedBy(11.dp)) {
  item { ScreenHeader(if(tab=="WIDGET") "استودیوی ویجت" else "تنظیمات",if(tab=="WIDGET") "شخصی‌سازی ویجت صفحه اصلی · Widget Studio" else "منابع، تجمیع قیمت و بروزرسانی") }
  item { Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) { listOf("SOURCES" to "منابع","GENERAL" to "عمومی","WIDGET" to "ویجت").forEach { (v,l)->FilterChip(tab==v,{tab=v},label={Text(l)},modifier=Modifier.weight(1f)) } } }
  when(tab) {
   "SOURCES"->{
    item { PremiumCard {
     Text(RefreshStatus.label(context),color=Gold,fontSize=12.sp)
     if(s.refreshMode=="MANUAL") TextButton({s.refreshMode="INTERVAL";s.refreshSeconds=20;changed()}) { Text("فعال‌سازی بروزرسانی خودکار هر ۲۰ ثانیه") }
     else Text("بروزرسانی بازار و ویجت از یک تنظیم مشترک استفاده می‌کند.",color=Muted,fontSize=11.sp)
    } }
    item { GoldCard { SectionTitle("منابع داخلی",Icons.Rounded.Layers)
     listOf("JUST" to "JUST / Telegram","TALA" to "Tala.ir API").forEach { (id,label)->
      Row(verticalAlignment=Alignment.CenterVertically) {
       Icon(if(id=="JUST") Icons.Rounded.Send else Icons.Rounded.BarChart,null,tint=Gold,modifier=Modifier.size(24.dp))
       Column(Modifier.weight(1f).padding(horizontal=8.dp)) { Text(label,fontWeight=FontWeight.Bold,fontSize=14.sp,lineHeight=19.sp);Text(if(id=="JUST") s.justUrl else s.talaUrl,color=Muted,fontSize=10.sp,lineHeight=14.sp,maxLines=1) }
       Switch(if(id=="JUST") s.justEnabled else s.talaEnabled,{if(id=="JUST") s.justEnabled=it else s.talaEnabled=it;changed()})
      }
      var testing by remember { mutableStateOf(false) }
      Row { TextButton({builtin=id}) { Icon(Icons.Rounded.Edit,null,Modifier.size(16.dp));Text("ویرایش") };TextButton({testing=true;scope.launch { try { if(id=="JUST") SourceTester(context).just(s.justUrl) else SourceTester(context).tala(s.talaUrl,m.talaApiKey) } finally { testing=false;revision++ } }},enabled=!testing) { Text(if(testing) "در حال تست…" else "Test Source") } }
      key(revision) { HealthDetails(s.health(id)) };if(id=="JUST") HorizontalDivider(color=Stroke)
     }
    } }
    item { GoldButton("افزودن منبع",{editingSite=null;siteEditor=true},icon=Icons.Rounded.Add);Text("یک آدرس سایت برای همهٔ دارایی‌ها",color=Muted,fontSize=11.sp) }
    items(sites,key={it.id}) { site->PremiumCard {
     Row(verticalAlignment=Alignment.CenterVertically) { Icon(Icons.Rounded.Language,null,tint=Gold);Column(Modifier.weight(1f).padding(horizontal=8.dp)) { Text(site.name,fontWeight=FontWeight.Bold);Text("${site.bindings.size} دارایی · "+if(site.includeInAverage) "در تجمیع" else "مستقیم",color=Muted,fontSize=11.sp) };Switch(site.enabled,{s.saveSite(site.copy(enabled=it));changed()}) }
     Text(site.bindings.joinToString("، ") { Assets.label(it.asset) },fontSize=11.sp,color=Muted)
     ToggleLine("استفاده در میانگین",site.includeInAverage){s.saveSite(site.copy(includeInAverage=it));changed()}
     var weight by remember(site.weight) { mutableStateOf(site.weight.toString()) };var priority by remember(site.priority) { mutableStateOf(site.priority.toString()) }
     Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) { PremiumOutlinedField(weight,{weight=it},"وزن",Modifier.weight(1f));PremiumOutlinedField(priority,{priority=it},"اولویت",Modifier.weight(1f)) }
     TextButton({s.saveSite(site.copy(weight=PriceExtraction.normalize(weight).toDouble(),priority=PriceExtraction.normalize(priority).toInt()));changed()},enabled=PriceExtraction.normalize(weight).toDoubleOrNull()?.let { it>0&&it.isFinite() }==true&&PriceExtraction.normalize(priority).toIntOrNull()?.let { it>0 }==true) { Text("اعمال وزن و اولویت") }
     Row { TextButton({editingSite=site;siteEditor=true}) { Text("شناسایی دوباره") };TextButton({MarketWorker.refreshNow(context,true)}) { Text("دریافت قیمت‌ها") };TextButton({s.deleteSite(site.id);changed()}) { Text("حذف",color=Red) } }
     val errors=site.sources().map { s.health(it.id) }.filter { !it.ok&&it.error.isNotBlank() }
     if(errors.isNotEmpty()) Text("${errors.size} دارایی دریافت نشد · ${errors.first().error}",color=Gold,fontSize=10.sp)
    } }
    item { TextButton({editing=SourceStore.newSource()}) { Text("افزودن منبع پیشرفته یا تک‌دارایی") } }
    items(sources,key={it.id}) { source->PremiumCard {
     Row(verticalAlignment=Alignment.CenterVertically) { Icon(assetIcon(source.asset),null,tint=Gold);Column(Modifier.weight(1f).padding(horizontal=8.dp)) { Text(source.name,fontWeight=FontWeight.Bold);if(source.needsReview) Text("نیازمند شناسایی دوباره؛ قیمت قبلی نامعتبر است",color=Gold,fontSize=10.sp);Text(Assets.label(source.asset)+if(source.includeInAverage) " · در تجمیع" else " · مستقیم",color=Muted,fontSize=11.sp,lineHeight=15.sp) };Switch(source.enabled,{s.upsert(source.copy(enabled=it));changed()}) }
     var testing by remember { mutableStateOf(false) }
     Row { TextButton({editing=source}) { Icon(Icons.Rounded.Edit,null,Modifier.size(16.dp));Text("ویرایش") };TextButton({s.delete(source.id);changed()}) { Icon(Icons.Rounded.DeleteOutline,null,tint=Red,modifier=Modifier.size(16.dp));Text("حذف",color=Red) };TextButton({testing=true;scope.launch { try { SourceTester(context).test(source) } finally { testing=false;revision++ } }},enabled=!testing) { Text(if(testing) "…" else "تست") } }
     key(revision) { HealthDetails(s.health(source.id),source.asset) }
    } }
    item { Text("دسترسی Tala به کلید معتبر و پاسخ سازگار نیاز دارد؛ فعال‌سازی به معنی تأیید اتصال نیست.",color=Muted,fontSize=11.sp,lineHeight=15.sp) }
   }
   "GENERAL"->{ item { AggregationCard(s,::changed) };item { RefreshSettings(s,::changed) };item { CacheSettings(s,::changed) } }
   else->item { WidgetStudio(s,::changed) }
  }
  item { Spacer(Modifier.height(12.dp)) }
 }
 if(siteEditor) SiteEditor(editingSite,{siteEditor=false}) { s.saveSite(it);siteEditor=false;changed();MarketWorker.refreshNow(context,true) }
 editing?.let { src->SourceEditor(src,{editing=null}) { s.upsert(it);editing=null;changed() } }
 if(builtin.isNotEmpty()) {
  var url by remember(builtin) { mutableStateOf(if(builtin=="JUST") s.justUrl else s.talaUrl) };var key by remember(builtin) { mutableStateOf(m.talaApiKey) }
  AlertDialog(onDismissRequest={builtin=""},title={Text(if(builtin=="JUST") "JUST / Telegram" else "Tala.ir")},text={Column(verticalArrangement=Arrangement.spacedBy(10.dp)) { LtrField(url,{url=it},"Endpoint URL");if(builtin=="TALA") SecretField(key,{key=it},"API Key") }},confirmButton={TextButton({if(builtin=="JUST") s.justUrl=url.trim() else { s.talaUrl=url.trim();m.talaApiKey=key };builtin="";changed()},enabled=url.startsWith("https://")) { Text("ذخیره") }},dismissButton={TextButton({builtin=""}) { Text("انصراف") }})
 }
}
