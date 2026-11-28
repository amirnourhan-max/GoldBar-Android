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
 var tab by remember { mutableStateOf("SOURCES") };var sources by remember { mutableStateOf(s.loadSources()) };var editing by remember { mutableStateOf<SourceConfig?>(null) };var builtin by remember { mutableStateOf("") };var revision by remember { mutableIntStateOf(0) }
 fun changed() { sources=s.loadSources();revision++;RefreshController.apply(context,userInitiated=true);MarketWidget.updateAll(context);onChanged() }
 LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal=14.dp),verticalArrangement=Arrangement.spacedBy(11.dp)) {
  item { ScreenHeader(if(tab=="WIDGET") "استودیوی ویجت" else "تنظیمات",if(tab=="WIDGET") "شخصی‌سازی ویجت صفحه اصلی · Widget Studio" else "منابع، تجمیع قیمت و بروزرسانی") }
  item { Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) { listOf("SOURCES" to "منابع","GENERAL" to "عمومی","WIDGET" to "ویجت").forEach { (v,l)->FilterChip(tab==v,{tab=v},label={Text(l)},modifier=Modifier.weight(1f)) } } }
  when(tab) {
   "SOURCES"->{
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
    item { GoldButton("افزودن منبع",{editing=SourceStore.newSource()},icon=Icons.Rounded.Add) }
    items(sources,key={it.id}) { source->PremiumCard {
     Row(verticalAlignment=Alignment.CenterVertically) { Icon(assetIcon(source.asset),null,tint=Gold);Column(Modifier.weight(1f).padding(horizontal=8.dp)) { Text(source.name,fontWeight=FontWeight.Bold);Text(Assets.label(source.asset)+if(source.includeInAverage) " · در تجمیع" else " · مستقیم",color=Muted,fontSize=11.sp,lineHeight=15.sp) };Switch(source.enabled,{s.upsert(source.copy(enabled=it));changed()}) }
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
 editing?.let { src->SourceEditor(src,{editing=null}) { s.upsert(it);editing=null;changed() } }
 if(builtin.isNotEmpty()) {
  var url by remember(builtin) { mutableStateOf(if(builtin=="JUST") s.justUrl else s.talaUrl) };var key by remember(builtin) { mutableStateOf(m.talaApiKey) }
  AlertDialog(onDismissRequest={builtin=""},title={Text(if(builtin=="JUST") "JUST / Telegram" else "Tala.ir")},text={Column(verticalArrangement=Arrangement.spacedBy(10.dp)) { LtrField(url,{url=it},"Endpoint URL");if(builtin=="TALA") SecretField(key,{key=it},"API Key") }},confirmButton={TextButton({if(builtin=="JUST") s.justUrl=url.trim() else { s.talaUrl=url.trim();m.talaApiKey=key };builtin="";changed()},enabled=url.startsWith("https://")) { Text("ذخیره") }},dismissButton={TextButton({builtin=""}) { Text("انصراف") }})
 }
}
@Composable fun HealthDetails(h:SourceHealth,asset:String="") {
 if(h.checkedAt==0L) { Text("هنوز تست نشده",color=Muted,fontSize=10.sp,lineHeight=14.sp);return }
 Text(if(h.ok) "استخراج موفق: ${priceFmt(h.lastValue,if(asset==Assets.OUNCE) 2 else 0)}" else "خطا: ${h.error}",color=if(h.ok) Green else Red,fontSize=11.sp,lineHeight=15.sp)
 Text("HTTP: ${if(h.httpStatus>0) h.httpStatus else "—"} · ${h.latencyMs} ms · آخرین موفق: ${timeLabel(h.lastSuccessAt)}",color=Muted,fontSize=10.sp,lineHeight=14.sp)
}
@Composable private fun AggregationCard(s:SourceStore,onChanged:()->Unit) {
 var method by remember { mutableStateOf(s.aggregationMethod) };var threshold by remember { mutableStateOf(s.outlierPercent.toString()) };var enabled by remember { mutableStateOf(s.outlierEnabled) };var fallback by remember { mutableStateOf(s.fallbackSource) }
 GoldCard { SectionTitle("تنظیمات تجمیع قیمت",Icons.Rounded.Hub)
  LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) { items(listOf("SMART" to "هوشمند","MEAN" to "میانگین","MEDIAN" to "میانه","WEIGHTED" to "وزنی")) { (v,l)->FilterChip(method==v,{method=v;s.aggregationMethod=v;onChanged()},label={Text(l)}) } }
  Text("هوشمند: وزن با اولویت منبع ترکیب می‌شود. عدد اولویت کوچک‌تر، اعتبار بیشتر دارد.",color=Muted,fontSize=11.sp,lineHeight=15.sp)
  ToggleLine("حذف داده‌های پرت",enabled){enabled=it;s.outlierEnabled=it;onChanged()}
  PremiumOutlinedField(threshold,{threshold=it},"آستانه اختلاف با میانه (%)",Modifier.fillMaxWidth())
  Text("منبع جایگزین در صورت تعارض",color=Gold,fontSize=12.sp,lineHeight=16.sp)
  LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) { item { FilterChip(fallback.isEmpty(),{fallback=""},label={Text("بدون جایگزین")}) };items(listOf("JUST" to "JUST","TALA" to "Tala")+s.loadSources().map { it.id to it.name }) { (id,name)->FilterChip(fallback==id,{fallback=id},label={Text(name)}) } }
  GoldButton("اعمال تجمیع",{s.outlierPercent=PriceExtraction.normalize(threshold).toDouble();s.fallbackSource=fallback;onChanged()},enabled=PriceExtraction.normalize(threshold).toDoubleOrNull()?.let { it in 0.1..50.0 }==true)
 }
}
@Composable fun RefreshSettings(s:SourceStore,onChanged:()->Unit) {
 var mode by remember { mutableStateOf(s.refreshMode) };var unit by remember { mutableStateOf(if(s.refreshSeconds%60==0L) "MIN" else "SEC") };var value by remember { mutableStateOf((if(unit=="MIN") s.refreshSeconds/60 else s.refreshSeconds).toString()) }
 PremiumCard { SectionTitle("رفتار بروزرسانی",Icons.Rounded.Sync)
  LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) { items(listOf("MANUAL" to "دستی","INTERVAL" to "زمان دلخواه","CHANGE" to "فقط تغییر قیمت")) { (v,l)->FilterChip(mode==v,{mode=v},label={Text(l)}) } }
  if(mode!="MANUAL") {
   PremiumOutlinedField(value,{value=it},"Value · مقدار",Modifier.fillMaxWidth());Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) { FilterChip(unit=="SEC",{unit="SEC"},label={Text("Seconds · ثانیه")});FilterChip(unit=="MIN",{unit="MIN"},label={Text("Minutes · دقیقه")}) }
   Text("از ۵ ثانیه تا ۲۴ ساعت. زیر ۱۵ دقیقه: حالت زنده با اعلان. Android ممکن است پس از اتمام سقف زمانی آن را متوقف کند.",color=Muted,fontSize=11.sp,lineHeight=15.sp)
  } else Text("فقط دکمه بروزرسانی شبکه را فعال می‌کند؛ بازشدن برنامه و افزودن ویجت قیمت جدید نمی‌گیرند.",color=Muted,fontSize=11.sp,lineHeight=15.sp)
  if(s.refreshError.isNotBlank()) Text(s.refreshError,color=Gold,fontSize=11.sp,lineHeight=15.sp)
  val n=PriceExtraction.normalize(value).toLongOrNull();val seconds=n?.takeIf { it in 1..86400 }?.let { it*if(unit=="MIN") 60 else 1 }
  GoldButton(if(s.livePaused&&mode!="MANUAL") "فعال‌سازی دوباره حالت زنده" else "ذخیره بروزرسانی",{s.refreshMode=mode;if(seconds!=null) s.refreshSeconds=seconds;onChanged()},enabled=mode=="MANUAL"||seconds!=null&&seconds in 5..86400)
 }
}
@Composable private fun CacheSettings(s:SourceStore,onChanged:()->Unit) {
 val context=LocalContext.current;val scope=rememberCoroutineScope();var show by remember { mutableStateOf(s.showCached) };var age by remember { mutableStateOf(s.maxCacheAgeMinutes.toString()) };var message by remember { mutableStateOf("") }
 PremiumCard { SectionTitle("قیمت ذخیره‌شده و تاریخچه",Icons.Rounded.History)
  ToggleLine("نمایش آخرین قیمت ذخیره‌شده",show){show=it;s.showCached=it;onChanged()};Text("Show cached price when offline · همیشه با برچسب Cached",color=Muted,fontSize=10.sp,lineHeight=14.sp)
  PremiumOutlinedField(age,{age=it},"Maximum cache age · دقیقه",Modifier.fillMaxWidth())
  TextButton({PriceExtraction.normalize(age).toLongOrNull()?.let { s.maxCacheAgeMinutes=it.coerceIn(1,43200) };onChanged()}) { Text("اعمال عمر Cache") }
  OutlinedButton({MarketStore(context).clear();MarketWidget.updateAll(context);onChanged();message="Cache قیمت پاک شد"},Modifier.fillMaxWidth()) { Text("Clear Price Cache") }
  OutlinedButton({scope.launch { withContext(Dispatchers.IO) { PriceHistoryDb(context).use { it.clear() } };message="تاریخچه قیمت پاک شد" }},Modifier.fillMaxWidth()) { Text("Clear Price History") }
  if(message.isNotBlank()) Text(message,color=Green,fontSize=11.sp,lineHeight=15.sp)
 }
}
@Composable fun WidgetStudio(store:SourceStore,onChanged:()->Unit) {
 val context=LocalContext.current;var o by remember { mutableStateOf(store.widgetOptions()) };var saved by remember { mutableStateOf(false) };val quotes=WidgetRenderer.quotes(context,o)
 Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
  Text("پیش‌نمایش زنده · همان رسم ویجت اصلی",color=Gold,fontSize=12.sp,lineHeight=16.sp)
  BoxWithConstraints(Modifier.fillMaxWidth()) { val width=(maxWidth.value*2).toInt();val height=(100+o.assets.take(o.rows).size*52).coerceAtLeast(150)*2;val bitmap=remember(o,quotes,width) { WidgetRenderer.render(context,o,quotes,width,height) }
   Box { Image(bitmap.asImageBitmap(),"پیش‌نمایش واقعی ویجت",Modifier.fillMaxWidth().height((height/2).dp));if(o.showRefresh) Icon(Icons.Rounded.Refresh,"بروزرسانی ویجت",tint=Color(WidgetRenderer.color(o.accent,0xffe4bd67.toInt())),modifier=Modifier.align(Alignment.BottomEnd).padding(12.dp).size(21.dp)) }
  }
  PremiumCard { SectionTitle("محتوای ویجت",Icons.Rounded.Widgets)
   LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) { items(Assets.all.filter { it!=Assets.COIN_HAVALEH }) { a->FilterChip(a in o.assets,{o=o.copy(assets=if(a in o.assets) o.assets-a else o.assets+a);saved=false},label={Text(Assets.label(a))}) } }
   o.assets.forEachIndexed { index,a->
    Row(verticalAlignment=Alignment.CenterVertically) { Text(Assets.label(a),Modifier.weight(1f),fontSize=12.sp,lineHeight=16.sp);IconButton({val list=o.assets.toMutableList();java.util.Collections.swap(list,index,index-1);o=o.copy(assets=list)},enabled=index>0) { Icon(Icons.Rounded.KeyboardArrowUp,"بالاتر") };IconButton({val list=o.assets.toMutableList();java.util.Collections.swap(list,index,index+1);o=o.copy(assets=list)},enabled=index<o.assets.lastIndex) { Icon(Icons.Rounded.KeyboardArrowDown,"پایین‌تر") } }
    LazyRow(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
     item { FilterChip(o.sources[a].isNullOrEmpty(),{o=o.copy(sources=o.sources+(a to ""))},label={Text("قیمت تجمیعی",fontSize=10.sp,lineHeight=14.sp)}) }
     items((if(a in listOf(Assets.ABSHODEH,Assets.GOLD18,Assets.GRAM,Assets.COIN_CASH)) listOf(SourceConfig("JUST","JUST",a,"")) else emptyList())+(if(a in listOf(Assets.GOLD18,Assets.USD,Assets.EUR)) listOf(SourceConfig("TALA","Tala.ir",a,"")) else emptyList())+store.loadSources().filter { it.asset==a }) { source->FilterChip(o.sources[a]==source.id,{o=o.copy(sources=o.sources+(a to source.id))},label={Text(source.name,fontSize=10.sp,lineHeight=14.sp)}) }
    }
   }
   Text("تعداد ردیف‌ها: ${o.rows}",fontSize=12.sp,lineHeight=16.sp);Slider(o.rows.toFloat(),{o=o.copy(rows=it.toInt())},valueRange=1f..8f,steps=6)
  }
  PremiumCard { SectionTitle("ظاهر ویجت",Icons.Rounded.Palette)
   Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) { listOf("AMOLED","DARK","LIGHT").forEach { t->FilterChip(o.theme==t,{o=o.copy(theme=t,background="",text="")},label={Text(t,fontSize=11.sp,lineHeight=15.sp)}) } }
   LtrField(o.background,{o=o.copy(background=it)},"Background color · #RRGGBB (خالی = تم)");LtrField(o.accent,{o=o.copy(accent=it)},"Accent color · #RRGGBB");LtrField(o.text,{o=o.copy(text=it)},"Text color · #RRGGBB (خالی = تم)")
   Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) { listOf("#E4BD67","#38DC89","#53A4FF","#C08AFF","#FF747A").forEach { c->Box(Modifier.size(29.dp).background(Color(android.graphics.Color.parseColor(c)),androidx.compose.foundation.shape.CircleShape).clickable { o=o.copy(accent=c) }) } }
   Text("Opacity · ${o.opacity}%",fontSize=12.sp,lineHeight=16.sp);Slider(o.opacity.toFloat(),{o=o.copy(opacity=it.toInt())},valueRange=0f..100f)
   Text("گردی گوشه · ${o.radius} dp",fontSize=12.sp,lineHeight=16.sp);Slider(o.radius.toFloat(),{o=o.copy(radius=it.toInt())},valueRange=0f..40f)
   Text("فاصله داخلی · ${o.padding} dp",fontSize=12.sp,lineHeight=16.sp);Slider(o.padding.toFloat(),{o=o.copy(padding=it.toInt())},valueRange=4f..32f)
   Text("اندازه فونت · ${o.fontSize} sp",fontSize=12.sp,lineHeight=16.sp);Slider(o.fontSize.toFloat(),{o=o.copy(fontSize=it.toInt())},valueRange=11f..28f)
  }
  PremiumCard { SectionTitle("موارد نمایش",Icons.Rounded.Visibility)
   ToggleLine("نام منبع",o.showSource){o=o.copy(showSource=it)};ToggleLine("زمان بروزرسانی",o.showTime){o=o.copy(showTime=it)};ToggleLine("فلش روند",o.showTrend){o=o.copy(showTrend=it)};ToggleLine("درصد تغییر",o.showChange){o=o.copy(showChange=it)};ToggleLine("وضعیت زنده",o.showLive){o=o.copy(showLive=it)};ToggleLine("عنوان",o.showHeader){o=o.copy(showHeader=it)};ToggleLine("دکمه Refresh",o.showRefresh){o=o.copy(showRefresh=it)}
  }
  RefreshSettings(store,onChanged)
  GoldButton(if(saved) "تنظیمات اعمال شد" else "ذخیره و اعمال تنظیمات ویجت",{store.saveWidgetOptions(o);MarketWidget.updateAll(context);saved=true;onChanged()})
 }
}
@Composable fun LtrField(value:String,onChange:(String)->Unit,label:String) { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { PremiumOutlinedField(value,onChange,label,Modifier.fillMaxWidth()) } }
@Composable private fun SecretField(value:String,onChange:(String)->Unit,label:String) { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { OutlinedTextField(value,onChange,label={Text(label,fontSize=12.sp,lineHeight=16.sp)},modifier=Modifier.fillMaxWidth(),visualTransformation=PasswordVisualTransformation(),singleLine=true) } }
@Composable private fun SourceEditor(source:SourceConfig,onDismiss:()->Unit,onSave:(SourceConfig)->Unit) {
 var draft by remember(source.id) { mutableStateOf(source) };var weight by remember { mutableStateOf(source.weight.toString()) };var priority by remember { mutableStateOf(source.priority.toString()) };var multiplier by remember { mutableStateOf(source.multiplier.toString()) }
 var health by remember { mutableStateOf<SourceHealth?>(null) };var testing by remember { mutableStateOf(false) };var error by remember { mutableStateOf("") };val scope=rememberCoroutineScope();val context=LocalContext.current
 fun current()=draft.copy(weight=PriceExtraction.normalize(weight).toDoubleOrNull() ?: 0.0,priority=PriceExtraction.normalize(priority).toIntOrNull() ?: 0,multiplier=PriceExtraction.normalize(multiplier).toDoubleOrNull() ?: 0.0)
 Dialog(onDismissRequest=onDismiss) { Surface(shape=androidx.compose.foundation.shape.RoundedCornerShape(24.dp),color=SurfaceDeep) { Column(Modifier.fillMaxWidth().heightIn(max=700.dp).padding(16.dp).verticalScroll(rememberScrollState()).imePadding(),verticalArrangement=Arrangement.spacedBy(9.dp)) {
  SectionTitle("تنظیم منبع",Icons.Rounded.Link);PremiumOutlinedField(draft.name,{draft=draft.copy(name=it)},"Name · نام",Modifier.fillMaxWidth())
  LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) { items(Assets.all) { a->FilterChip(draft.asset==a,{draft=draft.copy(asset=a)},label={Text(Assets.label(a))}) } }
  LtrField(draft.url,{draft=draft.copy(url=it)},"URL · HTTPS");ToggleLine("فعال",draft.enabled){draft=draft.copy(enabled=it)};ToggleLine("Include in aggregation",draft.includeInAverage){draft=draft.copy(includeInAverage=it)}
  LtrField(priority,{priority=it},"Priority · عدد کمتر = اولویت بیشتر");LtrField(weight,{weight=it},"Weight · وزن منبع")
  LtrField(draft.jsonPath,{draft=draft.copy(jsonPath=it)},"JSONPath · $.data.price");LtrField(draft.cssSelector,{draft=draft.copy(cssSelector=it)},"CSS Selector · .price");LtrField(draft.regex,{draft=draft.copy(regex=it)},"Regex · گروه اول قیمت است")
  Text("JSONPath یا CSS ابتدا اجرا می‌شود؛ Regex اختیاری روی نتیجه اعمال می‌شود.",fontSize=10.sp,lineHeight=14.sp,color=Muted)
  LtrField(multiplier,{multiplier=it},"Multiplier · ضریب")
  LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) { items(listOf("NONE" to "واحد پایه","RIAL_TO_TOMAN" to "ریال → تومان","MITHQAL740_TO_GRAM750" to "مثقال ۷۴۰ → گرم ۷۵۰")) { (v,l)->FilterChip(draft.unitConversion==v,{draft=draft.copy(unitConversion=v)},label={Text(l,fontSize=11.sp,lineHeight=15.sp)}) } }
  Text("واحد پایه تومان است؛ اونس به دلار با دو رقم اعشار. قیمت آبشده به مثقال است.",color=Muted,fontSize=10.sp,lineHeight=14.sp)
  SecretField(draft.apiKey,{draft=draft.copy(apiKey=it)},"API Key");LtrField(draft.apiHeader,{draft=draft.copy(apiHeader=it)},"API Key Header");SecretField(draft.token,{draft=draft.copy(token=it)},"Bearer Token")
  ToggleLine("Username / Password",draft.useLogin){draft=draft.copy(useLogin=it)}
  if(draft.useLogin) { LtrField(draft.username,{draft=draft.copy(username=it)},"Username");SecretField(draft.password,{draft=draft.copy(password=it)},"Password") }
  ToggleLine("OTP Header",draft.useSmsOtp){draft=draft.copy(useSmsOtp=it)}
  if(draft.useSmsOtp) { SecretField(draft.otpCode,{draft=draft.copy(otpCode=it)},"OTP");LtrField(draft.otpHeader,{draft=draft.copy(otpHeader=it)},"OTP Header") }
  Text("OTP فقط کد واردشده را در درخواست می‌فرستد؛ ورود تعاملی یا دریافت پیامک خودکار نیست.",color=Muted,fontSize=10.sp,lineHeight=14.sp)
  OutlinedTextField(draft.customHeaders,{draft=draft.copy(customHeaders=it)},label={Text("Custom Headers · Name: Value")},minLines=2,modifier=Modifier.fillMaxWidth())
  health?.let { HealthDetails(it,draft.asset) }
  OutlinedButton({testing=true;scope.launch { try { health=SourceTester(context).test(current()) } finally { testing=false } }},enabled=!testing,modifier=Modifier.fillMaxWidth()) { Text(if(testing) "در حال تست…" else "Test Source") }
  if(error.isNotBlank()) Text(error,color=Red,fontSize=11.sp,lineHeight=15.sp)
  GoldButton("ذخیره منبع",{val s=current();if(s.name.isBlank()||!s.url.startsWith("https://")||s.weight<=0||!s.weight.isFinite()||s.multiplier<=0||!s.multiplier.isFinite()||s.priority<1||(s.regex.isBlank()&&s.jsonPath.isBlank()&&s.cssSelector.isBlank())) error="نام، HTTPS، روش استخراج و ضرایب مثبت لازم است." else onSave(s)})
  TextButton(onDismiss,Modifier.fillMaxWidth()) { Text("انصراف") }
 } } }
}
