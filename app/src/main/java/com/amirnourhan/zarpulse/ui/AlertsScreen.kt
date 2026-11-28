package com.amirnourhan.zarpulse.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.amirnourhan.zarpulse.data.*
import java.util.UUID
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun AlertsScreen(snapshot:MarketSnapshot,padding:PaddingValues) {
 val context=LocalContext.current;val store=remember { AlertStore(context) };var rules by remember { mutableStateOf(store.load()) };var editing by remember { mutableStateOf<PriceAlert?>(null) }
 LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal=14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
  item { ScreenHeader("هشدارها","مدیریت هشدار قیمت، تغییرات و اختلاف منابع") }
  item { GoldCard { SectionTitle("خلاصه هشدارها",Icons.Rounded.NotificationsActive)
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) { listOf("فعال" to rules.count { it.enabled },"اعلان امروز" to rules.count { it.lastTriggeredAt>System.currentTimeMillis()-86400000 },"غیرفعال" to rules.count { !it.enabled }).forEach { (l,c)->Column(horizontalAlignment=Alignment.CenterHorizontally) { Text(fmt(c.toLong()),color=Gold,fontSize=28.sp,lineHeight=38.sp,fontWeight=FontWeight.Bold);Text(l,color=Muted,fontSize=11.sp,lineHeight=15.sp) } } }
  } }
  if(rules.isEmpty()) item { PremiumCard { Text("هنوز هشداری تعریف نشده است",fontWeight=FontWeight.Bold);Text("دارایی، شرط و هدف را انتخاب کنید. هشدار پس از دریافت قیمت معتبر بررسی می‌شود.",color=Muted,fontSize=12.sp,lineHeight=16.sp) } }
  items(rules,key={it.id}) { rule->PremiumCard {
   Row(verticalAlignment=Alignment.CenterVertically) { Icon(assetIcon(rule.asset),null,tint=Gold);Spacer(Modifier.width(8.dp));Text(Assets.label(rule.asset),Modifier.weight(1f),fontWeight=FontWeight.Bold);Switch(rule.enabled,{store.update(rule.copy(enabled=it,wasHit=false));rules=store.load()}) }
   Text(when(rule.kind) { "CHANGE"->"تغییر ${rule.percent}٪ در ${rule.minutes} دقیقه";"DIVERGENCE"->"اختلاف منابع بیش از ${rule.percent}٪";else->(if(rule.above) "بالاتر از " else "پایین‌تر از ")+priceFmt(rule.target,if(rule.asset==Assets.OUNCE) 2 else 0)+(if(rule.asset==Assets.OUNCE) " دلار" else " تومان") },color=if(rule.above) Green else Red,fontSize=13.sp,lineHeight=18.sp)
   Row { TextButton({editing=rule}) { Icon(Icons.Rounded.Edit,null,Modifier.size(17.dp));Text("ویرایش") };TextButton({store.delete(rule.id);rules=store.load()}) { Icon(Icons.Rounded.DeleteOutline,null,tint=Red,modifier=Modifier.size(17.dp));Text("حذف",color=Red) } }
  } }
  item { GoldButton("هشدار جدید",{editing=PriceAlert(UUID.randomUUID().toString(),Assets.GOLD18,true,0)},icon=Icons.Rounded.Add) }
  item { Text("در حالت دستی، هشدار فقط پس از بروزرسانی شما بررسی می‌شود.",color=Muted,fontSize=11.sp,lineHeight=15.sp);Spacer(Modifier.height(8.dp)) }
 }
 editing?.let { initial->
  var asset by remember(initial.id) { mutableStateOf(initial.asset) };var kind by remember(initial.id) { mutableStateOf(initial.kind) };var above by remember(initial.id) { mutableStateOf(initial.above) }
  var target by remember(initial.id) { mutableStateOf(initial.target.takeIf { it>0 }?.let { java.math.BigDecimal.valueOf(it).movePointLeft(if(initial.asset==Assets.OUNCE) 2 else 0).toPlainString() }.orEmpty()) }
  var percent by remember(initial.id) { mutableStateOf(initial.percent.toString()) };var minutes by remember(initial.id) { mutableStateOf(initial.minutes.toString()) }
  ModalBottomSheet(onDismissRequest={editing=null},containerColor=SurfaceDeep) { Column(Modifier.fillMaxWidth().padding(18.dp).verticalScroll(rememberScrollState()).imePadding(),verticalArrangement=Arrangement.spacedBy(10.dp)) {
   SectionTitle("تنظیم هشدار",Icons.Rounded.AddAlert)
   LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) { items(Assets.all) { a->FilterChip(asset==a,{asset=a},label={Text(Assets.label(a))}) } }
   LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) { items(listOf("TARGET" to "قیمت هدف","CHANGE" to "تغییر درصدی","DIVERGENCE" to "اختلاف منابع")) { (v,l)->FilterChip(kind==v,{kind=v},label={Text(l)}) } }
   if(kind=="TARGET") { Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) { FilterChip(above,{above=true},label={Text("بالاتر از")});FilterChip(!above,{above=false},label={Text("پایین‌تر از")}) };PremiumOutlinedField(target,{target=it},if(asset==Assets.OUNCE) "قیمت هدف (دلار)" else "قیمت هدف (تومان)",Modifier.fillMaxWidth()) }
   else PremiumOutlinedField(percent,{percent=it},"درصد تغییر / اختلاف",Modifier.fillMaxWidth())
   if(kind=="CHANGE") PremiumOutlinedField(minutes,{minutes=it},"بازه (دقیقه)",Modifier.fillMaxWidth())
   val targetN=runCatching { PriceExtraction.normalize(target).toBigDecimal().movePointRight(if(asset==Assets.OUNCE) 2 else 0).longValueExact() }.getOrNull();val percentN=PriceExtraction.normalize(percent).toDoubleOrNull();val minutesN=PriceExtraction.normalize(minutes).toIntOrNull()
   GoldButton("ذخیره هشدار",{store.update(initial.copy(asset=asset,kind=kind,above=above,target=targetN ?: 0,percent=percentN ?: 2.0,minutes=minutesN ?: 5,wasHit=false));rules=store.load();editing=null},enabled=if(kind=="TARGET") targetN!=null&&targetN>0 else percentN!=null&&percentN>0&&percentN.isFinite()&&(kind!="CHANGE"||minutesN!=null&&minutesN in 1..43200))
  } }
 }
}
