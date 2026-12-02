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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke as LineStroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.amirnourhan.zarpulse.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable internal fun MarketScreen(snapshot:MarketSnapshot,loading:Boolean,hasSource:Boolean,onRefresh:()->Unit,p:PaddingValues) {
 val context=LocalContext.current
 var histories by remember { mutableStateOf(emptyMap<String,List<PricePoint>>()) }
 val assets=(Assets.all+snapshot.extra.keys).distinct()
 LaunchedEffect(snapshot.updatedAt) { histories=withContext(Dispatchers.IO) { PriceHistoryDb(context).use { db->assets.associateWith { db.query(it,System.currentTimeMillis()-86400000,80) } } } }
 LazyColumn(Modifier.fillMaxSize().padding(p).padding(horizontal=12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
  item { ScreenHeader("","") }
  item { Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
   Column(Modifier.weight(1f)) { Text(RefreshStatus.label(context),color=Gold,fontSize=10.sp);val error=SourceStore(context).refreshError;if(error.isNotBlank()) Text(error,color=Muted,fontSize=9.sp,maxLines=2) }
  } }
  if(!hasSource) item { Text("هیچ منبع فعالی تعریف نشده است",color=Muted,fontSize=11.sp,lineHeight=15.sp) }
  item { PremiumCard(accent=true) { val q=snapshot.abshodeh
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
     Text("آبشده",fontSize=19.sp,lineHeight=25.sp,fontWeight=FontWeight.Bold)
     Text("منبع: ${q.source.ifBlank { "—" }}",color=Muted,fontSize=10.sp,lineHeight=14.sp,maxLines=1)
     Text(priceFmt(q.value,q.decimals),fontSize=26.sp,lineHeight=33.sp,fontWeight=FontWeight.Bold,maxLines=1)
     Text("تومان / مثقال",color=Muted,fontSize=11.sp,lineHeight=15.sp)
     ChangeBadge(q)
     Text(timeLabel(q.timestamp),color=Muted,fontSize=10.sp,lineHeight=14.sp)
    }
    Box(Modifier.width(116.dp).height(114.dp)) {
     GoldBars(Modifier.fillMaxSize())
     IconButton(onRefresh,Modifier.align(Alignment.TopEnd).size(32.dp),enabled=!loading) { if(loading) CircularProgressIndicator(Modifier.size(16.dp),strokeWidth=2.dp) else Icon(Icons.Rounded.Refresh,"بروزرسانی",tint=Gold) }
    }
   }
   if(histories[Assets.ABSHODEH].orEmpty().size>=2) Sparkline(histories[Assets.ABSHODEH].orEmpty(),q.direction,Modifier.fillMaxWidth().height(19.dp))
  } }
  items(listOf(Assets.GOLD18,Assets.GRAM,Assets.COIN_CASH,Assets.USD,Assets.EUR,Assets.USDT).chunked(2)) { pair->
   Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
    pair.forEach { a->MarketTile(a,snapshot.quoteFor(a),histories[a].orEmpty(),Modifier.weight(1f).fillMaxHeight()) }
   }
  }
  item { MarketTile(Assets.OUNCE,snapshot.ounce,histories[Assets.OUNCE].orEmpty(),Modifier.fillMaxWidth(),true) }
  items(snapshot.extra.keys.toList()) { a->MarketTile(a,snapshot.quoteFor(a),histories[a].orEmpty(),Modifier.fillMaxWidth(),true) }
  item { Row(Modifier.fillMaxWidth().padding(bottom=6.dp),verticalAlignment=Alignment.CenterVertically) {
   IconButton(onRefresh,Modifier.size(32.dp),enabled=!loading) { Icon(Icons.Rounded.Refresh,"بروزرسانی پایین",tint=Gold) }
   Text(if(loading) "در حال دریافت…" else "آخرین دریافت: ${timeLabel(snapshot.updatedAt)}",color=Muted,fontSize=10.sp,lineHeight=14.sp)
  } }
 }
}
@Composable private fun MarketTile(a:String,q:Quote,points:List<PricePoint>,modifier:Modifier=Modifier,wide:Boolean=false) {
 PremiumCard(modifier) {
  Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
   Icon(assetIcon(a),null,tint=Gold,modifier=Modifier.size(18.dp));Spacer(Modifier.width(5.dp))
   Text(Assets.label(a),fontSize=13.sp,lineHeight=18.sp,fontWeight=FontWeight.Bold,maxLines=1,modifier=Modifier.weight(1f))
   if(wide) Text(priceFmt(q.value,q.decimals),fontSize=22.sp,lineHeight=28.sp,fontWeight=FontWeight.Bold)
  }
  if(!wide) Text(priceFmt(q.value,q.decimals),fontSize=22.sp,lineHeight=28.sp,fontWeight=FontWeight.Bold,maxLines=1)
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
   Text(Assets.unit(a),color=Muted,fontSize=10.sp,lineHeight=14.sp);ChangeBadge(q)
  }
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
   Text(q.source.ifBlank { "بدون منبع" },Modifier.weight(1f),color=Muted,fontSize=10.sp,lineHeight=14.sp,maxLines=1)
   Text(timeLabel(q.timestamp),color=Muted,fontSize=9.sp,lineHeight=14.sp)
  }
  Sparkline(points,q.direction,Modifier.fillMaxWidth().height(15.dp))
 }
}
@Composable internal fun Sparkline(points:List<PricePoint>,direction:Int,modifier:Modifier) {
 Canvas(modifier) {
  if(points.size<2) return@Canvas
  val low=points.minOf { it.value }.toDouble();val span=(points.maxOf { it.value }-low).coerceAtLeast(1.0)
  val path=Path();points.forEachIndexed { i,p->val x=size.width*i/(points.size-1);val y=(size.height*.9-(p.value-low)/span*size.height*.8).toFloat();if(i==0) path.moveTo(x,y) else path.lineTo(x,y) }
  drawPath(path,if(direction<0) Red else Green,style=LineStroke(1.2.dp.toPx()))
 }
}
@Composable fun ChangeBadge(q:Quote) {
 if(q.value!=null&&q.cached) InfoPill("Cached",Gold,Icons.Rounded.History)
 else InfoPill(q.changePercent?.let { String.format(java.util.Locale("fa"),"%+.2f%%",it) } ?: "—",if(q.value==null) Muted else if(q.direction<0) Red else Green,if(q.direction<0) Icons.Rounded.TrendingDown else if(q.direction>0) Icons.Rounded.TrendingUp else null)
}
