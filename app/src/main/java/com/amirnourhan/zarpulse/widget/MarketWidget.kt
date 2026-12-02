package com.amirnourhan.zarpulse.widget
import android.app.PendingIntent
import android.appwidget.*
import android.content.*
import android.graphics.*
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.res.ResourcesCompat
import com.amirnourhan.zarpulse.MainActivity
import com.amirnourhan.zarpulse.R
import com.amirnourhan.zarpulse.data.*
import java.text.*
import java.util.*
import kotlin.math.sqrt

/** Shared real renderer for Studio and launcher RemoteViews. No synthetic preview prices. */
object WidgetRenderer {
 fun quotes(context:Context,o:WidgetOptions):List<Quote> {
  val s=SourceStore(context);val snapshot=MarketStore(context).visible(s);val sources=s.loadSources();val now=System.currentTimeMillis()
  return o.assets.take(o.rows).map { a->val id=o.sources[a].orEmpty()
   if(id.isEmpty()) snapshot.quoteFor(a) else {
    val cfg=sources.find { it.id==id&&it.asset==a };val builtin=id in listOf("JUST","TALA");val h=s.health(if(builtin) "$id:$a" else id)
    val active=(if(id=="JUST") s.justEnabled else if(id=="TALA") s.talaEnabled else cfg?.enabled==true) && h.ok && (!builtin||s.health(id).ok)
    val valid=h.lastSuccessAt>0&&now-h.lastSuccessAt in 0..s.maxCacheAgeMinutes.coerceIn(1,43200)*60000
    Quote(Assets.label(a),if(valid&&(active||s.showCached)) h.lastValue else null,source=cfg?.name ?: if(builtin) id else "منبع حذف‌شده",timestamp=h.lastSuccessAt,cached=!active,sourceIds=setOf(id),unit=Assets.unit(a),decimals=Assets.decimals(a))
   }
  }
 }
 fun color(raw:String,fallback:Int)=runCatching { Color.parseColor(raw) }.getOrDefault(fallback)
 fun render(context:Context,o:WidgetOptions,quotes:List<Quote>,width:Int,height:Int):Bitmap {
  val b=Bitmap.createBitmap(width.coerceAtLeast(1),height.coerceAtLeast(1),Bitmap.Config.ARGB_8888);val c=Canvas(b);val scale=width/360f;c.scale(scale,scale)
  val h=height/scale;val light=o.theme=="LIGHT";val bg=color(o.background,when(o.theme) { "LIGHT"->0xfff5f2e9.toInt();"DARK"->0xff171d24.toInt();else->Color.BLACK })
  val accent=color(o.accent,0xffe4bd67.toInt());val fg=color(o.text,if(light) 0xff181a1e.toInt() else 0xfff7f3e9.toInt());val muted=if(light) 0xff616670.toInt() else 0xffa0a5ae.toInt()
  val p=Paint(Paint.ANTI_ALIAS_FLAG);val pad=minOf(o.padding.toFloat(),h*.06f);val right=360-pad;val rect=RectF(1f,1f,359f,h-1)
  p.color=(bg and 0xffffff) or ((255*o.opacity/100) shl 24);c.drawRoundRect(rect,o.radius.toFloat(),o.radius.toFloat(),p)
  p.color=accent;p.alpha=90;p.style=Paint.Style.STROKE;p.strokeWidth=1f;c.drawRoundRect(rect,o.radius.toFloat(),o.radius.toFloat(),p);p.style=Paint.Style.FILL;p.alpha=255
  p.typeface=ResourcesCompat.getFont(context,R.font.vazirmatn)
  fun text(t:String,x:Float,y:Float,size:Float,color:Int,align:Paint.Align=Paint.Align.RIGHT,maxWidth:Float=330f) {
   p.color=color;p.textSize=size;p.textAlign=align;var label=t
   while(label.length>2&&p.measureText(label)>maxWidth) label=label.dropLast(2)+"…"
   c.drawText(label,x,y,p)
  }
  var y=pad
  if(o.showHeader) { text("ZAR PULSE",right,y+16,15f,accent);y+=23 }
  val footer=if(o.showRefresh) 22f else 6f
  val available=h-y-pad-footer
  val count=minOf(quotes.size,(available/50f).toInt().coerceAtLeast(0))
  val rowHeight=if(count>0) (available/count).coerceAtMost(120f) else 0f
  val start=y
  for((index,q) in quotes.take(count).withIndex()) {
   val top=start+index*rowHeight
   val compact=rowHeight<78f
   val status=if(q.value==null) "بدون داده" else if(q.cached) "Cached" else "معتبر"
   val statusColor=if(q.value==null) muted else if(q.cached) accent else if(light) 0xff087d49.toInt() else 0xff38dc89.toInt()
   if(index>0) { p.color=muted;p.alpha=45;p.strokeWidth=.5f;c.drawLine(pad,top-4,right,top-4,p);p.alpha=255 }
   text(q.label,right,top+16,if(compact) 12f else 14f,fg,maxWidth=180f)
   if(o.showLive) text(status,pad,top+16,9f,statusColor,Paint.Align.LEFT,90f)
   val value=q.value?.let { NumberFormat.getNumberInstance(Locale("fa")).format(java.math.BigDecimal.valueOf(it).movePointLeft(q.decimals)) } ?: "—"
   val priceY=top+if(compact) 35 else 44
   text(value,right,priceY,(o.fontSize+6f).coerceAtMost(if(compact) 19f else 26f),fg,maxWidth=235f)
   if(o.showChange&&q.changePercent!=null&&q.value!=null) text(String.format(Locale("fa"),"%+.2f%%",q.changePercent),pad,priceY,11f,if(q.direction<0) 0xffed6169.toInt() else statusColor,Paint.Align.LEFT,85f)
   if(o.showTrend&&q.value!=null&&q.direction!=0&&!compact) {
    val x=105f;val yy=priceY-5;val dy=if(q.direction>0) -4f else 4f;p.color=if(q.direction<0) 0xffed6169.toInt() else statusColor;p.strokeWidth=1.6f
    c.drawLine(x-4,yy-dy,x+4,yy+dy,p);c.drawLine(x+4,yy+dy,x,yy+dy,p);c.drawLine(x+4,yy+dy,x+4,yy,p)
   }
   if(!compact) {
    text(q.unit,right,top+60,10f,muted,maxWidth=160f)
    if(o.showSource) text(q.source.ifBlank { "بدون منبع" },pad,top+60,10f,muted,Paint.Align.LEFT,150f)
    if(o.showTime&&rowHeight>=95f) text(if(q.timestamp>0) SimpleDateFormat("HH:mm:ss",Locale("fa")).format(Date(q.timestamp)) else "—",right,top+77,9f,muted)
   } else {
    text(q.unit,right,top+45,8f,muted,maxWidth=155f)
    if(o.showSource) text(q.source.ifBlank { "بدون منبع" },pad,top+45,8f,muted,Paint.Align.LEFT,145f)
   }
  }
  if(quotes.size>count) text("${quotes.size-count}+ مورد · برای نمایش کامل ویجت را بزرگ‌تر کنید",right,h-pad,9f,muted,maxWidth=260f)
  if(quotes.size<=count) text(RefreshStatus.label(context),right,h-pad,8f,muted,maxWidth=290f)
  return b
 }
}
object MarketWidget {
 fun updateAll(context:Context,onlyIfPriceChanged:Boolean=false) {
  val manager=AppWidgetManager.getInstance(context);val ids=manager.getAppWidgetIds(ComponentName(context,MarketWidgetReceiver::class.java))
  val o=SourceStore(context).widgetOptions();val quotes=WidgetRenderer.quotes(context,o);val signature=quotes.joinToString { "${it.label}:${it.value}:${it.cached}" }+RefreshStatus.label(context)+SourceStore(context).refreshError
  val prefs=context.getSharedPreferences("widget_render",0)
  ids.forEach { id->
   if(onlyIfPriceChanged&&prefs.getString("price_$id",null)==signature) return@forEach
   val bounds=manager.getAppWidgetOptions(id);val width=bounds.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,320).coerceIn(160,700);val height=bounds.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,230).coerceIn(90,700)
   val density=minOf(context.resources.displayMetrics.density,2f,sqrt(500000f/(width*height)))
   fun createViews(w:Int,h:Int):RemoteViews {
    val views=RemoteViews(context.packageName,R.layout.market_widget);views.setImageViewBitmap(R.id.widget_image,WidgetRenderer.render(context,o,quotes,(w*density).toInt(),(h*density).toInt()))
   views.setViewVisibility(R.id.widget_refresh,if(o.showRefresh) View.VISIBLE else View.GONE)
   views.setOnClickPendingIntent(R.id.widget_image,PendingIntent.getActivity(context,id,Intent(context,MainActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
   views.setOnClickPendingIntent(R.id.widget_refresh,PendingIntent.getBroadcast(context,id,Intent(context,MarketWidgetReceiver::class.java).setAction("com.amirnourhan.zarpulse.REFRESH"),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
    return views
   }
   val sizes=if(android.os.Build.VERSION.SDK_INT>=31) bounds.getParcelableArrayList<android.util.SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES) else null
   val views=if(android.os.Build.VERSION.SDK_INT>=31 && !sizes.isNullOrEmpty()) RemoteViews(sizes.take(8).associateWith { createViews(it.width.toInt().coerceIn(160,700),it.height.toInt().coerceIn(90,700)) }) else createViews(width,height)
   manager.updateAppWidget(id,views);prefs.edit().putString("price_$id",signature).putLong("render_$id",System.currentTimeMillis()).apply()
  }
 }
}
class MarketWidgetReceiver:AppWidgetProvider() {
 override fun onUpdate(context:Context,manager:AppWidgetManager,ids:IntArray) { MarketWidget.updateAll(context) }
 override fun onAppWidgetOptionsChanged(context:Context,manager:AppWidgetManager,id:Int,options:Bundle) { MarketWidget.updateAll(context) }
 override fun onReceive(context:Context,intent:Intent) { super.onReceive(context,intent);if(intent.action=="com.amirnourhan.zarpulse.REFRESH") { MarketWorker.refreshNow(context,true);MarketWidget.updateAll(context) } }
}
