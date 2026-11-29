package com.amirnourhan.zarpulse.ui
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.amirnourhan.zarpulse.data.*
import kotlinx.coroutines.*
import java.text.SimpleDateFormat
import java.util.*
@Composable fun ChartScreen(padding:PaddingValues) {
 val context=LocalContext.current;var asset by remember { mutableStateOf(Assets.ABSHODEH) };var range by remember { mutableStateOf("24h") }
 var from by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.US).format(Date(System.currentTimeMillis()-86400000))) };var to by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.US).format(Date())) }
 var points by remember { mutableStateOf(emptyList<PricePoint>()) };var comparison by remember { mutableStateOf(emptyMap<String,Long>()) };var error by remember { mutableStateOf("") }
 val snapshot=MarketStore(context).visible(SourceStore(context));val quote=snapshot.quoteFor(asset);val decimals=Assets.decimals(asset)
 val ranges=mapOf("1h" to 3600000L,"6h" to 21600000L,"24h" to 86400000L,"7d" to 604800000L,"30d" to 2592000000L)
 LaunchedEffect(asset,range,from,to,snapshot.updatedAt) {
  val date=SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.US).apply { isLenient=false };val end=if(range=="Custom") runCatching { date.parse(to)!!.time }.getOrNull() else System.currentTimeMillis();val start=if(range=="Custom") runCatching { date.parse(from)!!.time }.getOrNull() else end!!-ranges.getValue(range)
  if(start==null||end==null||start>=end) { error="تاریخ معتبر با قالب yyyy-MM-dd HH:mm وارد کنید.";points=emptyList();return@LaunchedEffect }
  error="";val data=withContext(Dispatchers.IO) { PriceHistoryDb(context).use { it.query(asset,start,until=end) to it.comparison(asset,start,end) } };points=data.first;comparison=data.second
 }
 LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal=14.dp),verticalArrangement=Arrangement.spacedBy(11.dp)) {
  item { ScreenHeader("نمودار قیمت","روند واقعی قیمت‌های ثبت‌شده در دستگاه") }
  item { LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) { items((listOf(Assets.ABSHODEH,Assets.GOLD18,Assets.USD,Assets.COIN_CASH,Assets.USDT,Assets.OUNCE)+SourceStore(context).loadSources().map { it.asset }).distinct()) { a->FilterChip(asset==a,{asset=a},label={Text(Assets.label(a))},leadingIcon={Icon(assetIcon(a),null,Modifier.size(16.dp))}) } } }
  item { LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) { items(ranges.keys.toList()+"Custom") { v->FilterChip(range==v,{range=v},label={Text(if(v=="Custom") "دلخواه" else v)}) } } }
  if(range=="Custom") item { PremiumCard { LtrField(from,{from=it},"From · yyyy-MM-dd HH:mm");LtrField(to,{to=it},"To · yyyy-MM-dd HH:mm") } }
  if(error.isNotBlank()) item { Text(error,color=Red,fontSize=11.sp,lineHeight=15.sp) }
  item { GoldCard {
   Row(verticalAlignment=Alignment.CenterVertically) { Icon(assetIcon(asset),null,tint=Gold);Spacer(Modifier.width(8.dp));Text(Assets.label(asset),fontWeight=FontWeight.Bold);Spacer(Modifier.weight(1f));ChangeBadge(quote) };Text("منبع: ${quote.source.ifBlank { "—" }}",color=Muted,fontSize=11.sp,lineHeight=15.sp)
   if(points.size>=2) { PriceChart(points);Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) { Text(timeLabel(points.first().time),color=Muted,fontSize=10.sp,lineHeight=14.sp);Text(timeLabel(points.last().time),color=Muted,fontSize=10.sp,lineHeight=14.sp) } }
   else Row(Modifier.fillMaxWidth().padding(vertical=16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) { Icon(Icons.Rounded.ShowChart,null,tint=Gold,modifier=Modifier.size(36.dp));Column { Text("در انتظار تاریخچه قیمت",fontWeight=FontWeight.Bold,fontSize=14.sp,lineHeight=19.sp);Text("پس از دریافت حداقل دو قیمت معتبر، نمودار ساخته می‌شود.",color=Muted,fontSize=11.sp,lineHeight=15.sp) } }
  } }
  item { PremiumCard { SectionTitle("خلاصه بازه",Icons.Rounded.BarChart);Text(priceFmt(quote.value,quote.decimals),fontSize=29.sp,lineHeight=39.sp,fontWeight=FontWeight.Bold);Text(Assets.unit(asset),color=Muted,fontSize=11.sp,lineHeight=15.sp);HorizontalDivider(color=Stroke)
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
    Column { Text("بیشینه",color=Muted,fontSize=11.sp,lineHeight=15.sp);Text(priceFmt(points.maxOfOrNull { it.value },decimals),color=Green,fontSize=13.sp,lineHeight=18.sp) }
    Column { Text("کمینه",color=Muted,fontSize=11.sp,lineHeight=15.sp);Text(priceFmt(points.minOfOrNull { it.value },decimals),color=Red,fontSize=13.sp,lineHeight=18.sp) }
    Column { Text("تغییر بازه",color=Muted,fontSize=11.sp,lineHeight=15.sp);val diff=if(points.size>=2) (points.last().value-points.first().value)*100.0/points.first().value else null;Text(diff?.let { String.format(Locale("fa"),"%+.2f%%",it) } ?: "—",color=if((diff ?: 0.0)<0) Red else Green,fontSize=13.sp,lineHeight=18.sp) }
   }
  } }
  if(comparison.isNotEmpty()) item { PremiumCard { SectionTitle("مقایسه منابع",Icons.Rounded.CompareArrows);val sources=SourceStore(context).loadSources();comparison.forEach { (id,v)->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) { Text(sources.find { it.id==id }?.name ?: id,color=Muted,fontSize=12.sp,lineHeight=16.sp);Text(priceFmt(v,decimals),fontSize=13.sp,lineHeight=18.sp) } } } }
  item { Spacer(Modifier.height(8.dp)) }
 }
}
@Composable private fun PriceChart(points:List<PricePoint>) {
 val low=points.minOf { it.value }.toDouble();val high=points.maxOf { it.value }.toDouble();val span=(high-low).coerceAtLeast(1.0);val start=points.first().time;val duration=(points.last().time-start).coerceAtLeast(1)
 Canvas(Modifier.fillMaxWidth().height(205.dp).padding(vertical=12.dp)) {
  repeat(5) { val y=size.height*it/4;drawLine(Color(0xFF202A27),Offset(0f,y),Offset(size.width,y),1f) };repeat(7) { val x=size.width*it/6;drawLine(Color(0xFF202A27),Offset(x,0f),Offset(x,size.height),1f) }
  val path=Path();points.forEachIndexed { i,p->val x=((p.time-start).toDouble()/duration*size.width).toFloat();val y=(size.height-(p.value-low)/span*size.height*.85-size.height*.07).toFloat();if(i==0) path.moveTo(x,y) else path.lineTo(x,y) }
  val area=Path().apply { addPath(path);lineTo(size.width,size.height);lineTo(0f,size.height);close() };drawPath(area,Brush.verticalGradient(listOf(Green.copy(alpha=.3f),Color.Transparent)));drawPath(path,Green,style=DrawStroke(2.dp.toPx(),cap=StrokeCap.Round,join=StrokeJoin.Round))
 }
}
