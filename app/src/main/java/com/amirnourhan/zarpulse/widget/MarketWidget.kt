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
    Quote(Assets.label(a),if(valid&&(active||s.showCached)) h.lastValue else null,source=cfg?.name ?: if(builtin) id else "منبع حذف‌شده",timestamp=h.lastSuccessAt,cached=!active,sourceIds=setOf(id),decimals=if(a==Assets.OUNCE) 2 else 0)
   }
  }
 }
 fun color(raw:String,fallback:Int)=runCatching { Color.parseColor(raw) }.getOrDefault(fallback)
 fun render(context:Context,o:WidgetOptions,quotes:List<Quote>,width:Int,height:Int):Bitmap {
  val b=Bitmap.createBitmap(width.coerceAtLeast(1),height.coerceAtLeast(1),Bitmap.Config.ARGB_8888);val c=Canvas(b);val scale=width/360f;c.scale(scale,scale)
  val h=height/scale;val light=o.theme=="LIGHT";val bg=color(o.background,when(o.theme) { "LIGHT"->0xfff5f2e9.toInt();"DARK"->0xff171d24.toInt();else->Color.BLACK })
  val accent=color(o.accent,0xffe4bd67.toInt());val fg=color(o.text,if(light) 0xff181a1e.toInt() else 0xfff7f3e9.toInt());val muted=if(light) 0xff616670.toInt() else 0xffa0a5ae.toInt()
  val p=Paint(Paint.ANTI_ALIAS_FLAG);val pad=o.padding.toFloat();val right=360-pad;val rect=RectF(1f,1f,359f,h-1)
  p.color=(bg and 0xffffff) or ((255*o.opacity/100) shl 24);c.drawRoundRect(rect,o.radius.toFloat(),o.radius.toFloat(),p)
  p.color=accent;p.alpha=90;p.style=Paint.Style.STROKE;p.strokeWidth=1f;c.drawRoundRect(rect,o.radius.toFloat(),o.radius.toFloat(),p);p.style=Paint.Style.FILL;p.alpha=255
  p.typeface=ResourcesCompat.getFont(context,R.font.vazirmatn)
  fun text(t:String,x:Float,y:Float,size:Float,color:Int,align:Paint.Align=Paint.Align.RIGHT,maxWidth:Float=330f) {
   p.color=color;p.textSize=size;p.textAlign=align;var label=t
   while(label.length>2&&p.measureText(label)>maxWidth) label=label.dropLast(2)+"…"
   c.drawText(label,x,y,p)
  }
  var y=pad+18
  if(o.showHeader) { text("ZAR PULSE",right,y,18f,accent);y+=28 }
  if(o.showLive) { val live=quotes.any { it.value!=null&&!it.cached };text(if(live) "داده معتبر" else if(quotes.any { it.value!=null }) "Cached" else "در انتظار داده",right,y,10f,if(live) 0xff35d98a.toInt() else muted);y+=20 }
  val footer=if(o.showTime) 22f else 0f;val rowHeight=((h-y-pad-footer)/quotes.size.coerceAtLeast(1)).coerceAtLeast(24f)
  for(q in quotes) { if(y+24>h-pad-footer) break
   text(q.label,right,y,o.fontSize.toFloat(),fg,maxWidth=130f)
   val value=q.value?.let { NumberFormat.getNumberInstance(Locale("fa")).format(java.math.BigDecimal.valueOf(it).movePointLeft(q.decimals)) } ?: "—"
   text(value,pad,y,o.fontSize+2f,fg,Paint.Align.LEFT,180f)
   if(o.showSource) text((if(q.cached&&q.value!=null) "Cached · " else "")+q.source.ifBlank { "بدون منبع" },right,y+17,9f,muted,maxWidth=175f)
   if(o.showChange&&q.changePercent!=null&&q.value!=null) text(String.format(Locale("fa"),"%+.2f%%",q.changePercent),pad,y+17,10f,if(q.direction<0) 0xffff7078.toInt() else 0xff35d98a.toInt(),Paint.Align.LEFT)
   if(o.showTrend&&q.value!=null&&q.direction!=0) { val x=185f;val yy=y-6;val dy=if(q.direction>0) -5f else 5f;p.color=if(q.direction<0) 0xffff7078.toInt() else 0xff35d98a.toInt();p.strokeWidth=1.8f;c.drawLine(x-5,yy-dy,x+5,yy+dy,p);c.drawLine(x+5,yy+dy,x,yy+dy,p);c.drawLine(x+5,yy+dy,x+5,yy,p) }
   y+=rowHeight
  }
  if(o.showTime) { val ts=quotes.maxOfOrNull { if(it.value!=null) it.timestamp else 0 } ?: 0;val label=if(ts>0) SimpleDateFormat("HH:mm:ss",Locale("fa")).format(Date(ts)) else "—";text("بروزرسانی: $label",right,h-pad,9f,muted) }
  return b
 }
}
object MarketWidget {
 fun updateAll(context:Context,onlyIfPriceChanged:Boolean=false) {
  val manager=AppWidgetManager.getInstance(context);val ids=manager.getAppWidgetIds(ComponentName(context,MarketWidgetReceiver::class.java))
  val o=SourceStore(context).widgetOptions();val quotes=WidgetRenderer.quotes(context,o);val signature=quotes.joinToString { "${it.label}:${it.value}:${it.cached}" }
  val prefs=context.getSharedPreferences("widget_render",0)
  ids.forEach { id->
   if(onlyIfPriceChanged&&prefs.getString("price_$id",null)==signature) return@forEach
   val bounds=manager.getAppWidgetOptions(id);val width=bounds.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,320).coerceIn(160,700);val height=bounds.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,230).coerceIn(90,700)
   val density=minOf(context.resources.displayMetrics.density,2f,sqrt(500000f/(width*height)))
   val views=RemoteViews(context.packageName,R.layout.market_widget);views.setImageViewBitmap(R.id.widget_image,WidgetRenderer.render(context,o,quotes,(width*density).toInt(),(height*density).toInt()))
   views.setViewVisibility(R.id.widget_refresh,if(o.showRefresh) View.VISIBLE else View.GONE)
   views.setOnClickPendingIntent(R.id.widget_image,PendingIntent.getActivity(context,id,Intent(context,MainActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
   views.setOnClickPendingIntent(R.id.widget_refresh,PendingIntent.getBroadcast(context,id,Intent(context,MarketWidgetReceiver::class.java).setAction("com.amirnourhan.zarpulse.REFRESH"),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
   manager.updateAppWidget(id,views);prefs.edit().putString("price_$id",signature).putLong("render_$id",System.currentTimeMillis()).apply()
  }
 }
}
class MarketWidgetReceiver:AppWidgetProvider() {
 override fun onUpdate(context:Context,manager:AppWidgetManager,ids:IntArray) { MarketWidget.updateAll(context) }
 override fun onAppWidgetOptionsChanged(context:Context,manager:AppWidgetManager,id:Int,options:Bundle) { MarketWidget.updateAll(context) }
 override fun onReceive(context:Context,intent:Intent) { super.onReceive(context,intent);if(intent.action=="com.amirnourhan.zarpulse.REFRESH") { MarketWorker.refreshNow(context,true);MarketWidget.updateAll(context) } }
}
