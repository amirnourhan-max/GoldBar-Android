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

@Composable internal fun AggregationCard(s:SourceStore,onChanged:()->Unit) {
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
  Text(RefreshStatus.label(LocalContext.current),color=Gold,fontSize=12.sp)
  Text("پس از محدودیت Android یا راه‌اندازی دستگاه، حالت پشتیبان حدود ۱۵ دقیقه ادامه می‌دهد؛ بازکردن برنامه حالت زنده را از سر می‌گیرد.",color=Muted,fontSize=10.sp)
  if(s.refreshError.isNotBlank()) Text(s.refreshError,color=Gold,fontSize=11.sp,lineHeight=15.sp)
  val n=PriceExtraction.normalize(value).toLongOrNull();val seconds=n?.takeIf { it in 1..86400 }?.let { it*if(unit=="MIN") 60 else 1 }
  GoldButton(if(s.livePaused&&mode!="MANUAL") "فعال‌سازی دوباره حالت زنده" else "ذخیره بروزرسانی",{s.refreshMode=mode;if(seconds!=null) s.refreshSeconds=seconds;onChanged()},enabled=mode=="MANUAL"||seconds!=null&&seconds in 5..86400)
 }
}
@Composable internal fun CacheSettings(s:SourceStore,onChanged:()->Unit) {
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
