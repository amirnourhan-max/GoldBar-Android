package com.amirnourhan.zarpulse.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.layout.*
import androidx.glance.text.*
import androidx.glance.unit.ColorProvider
import com.amirnourhan.zarpulse.data.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

class MarketWidget:GlanceAppWidget(){
    override val sizeMode:SizeMode=SizeMode.Responsive(setOf(
        DpSize(180.dp,105.dp),DpSize(320.dp,145.dp),DpSize(320.dp,205.dp)
    ))

    override suspend fun provideGlance(context:Context,id:GlanceId){
        val snapshot=MarketStore(context).load()
        val s=SourceStore(context)
        provideContent{ WidgetContent(snapshot,s) }
    }

    @Composable
    private fun WidgetContent(snapshot:MarketSnapshot,s:SourceStore){
        val size=LocalSize.current
        val rows=when{size.height>=185.dp->4;size.height>=135.dp->3;else->2}
        val dark=s.widgetTheme!="LIGHT"
        val bg=when(s.widgetTheme){
            "LIGHT"->Color(0xFFF4F1E8)
            "DARK"->Color(0xFF141920)
            else->Color(0xFF05070A)
        }.copy(alpha=s.widgetOpacity/100f)
        val primary=if(dark)Color(0xFFF5F2E9) else Color(0xFF17191D)
        val muted=if(dark)Color(0xFF929BA8) else Color(0xFF626A74)
        val accent=when(s.widgetAccent){
            "GREEN"->Color(0xFF35D98A);"BLUE"->Color(0xFF4A8FFF);"CYAN"->Color(0xFF39CFE5)
            "PURPLE"->Color(0xFFA56CFF);"RED"->Color(0xFFFF6B73);else->Color(0xFFE3BB57)
        }
        val hasSource=s.hasAnyActiveSource()

        Column(
            GlanceModifier.fillMaxSize().background(ColorProvider(bg)).cornerRadius(s.widgetRadius.dp)
                .padding(horizontal=16.dp,vertical=12.dp)
        ){
            Row(GlanceModifier.fillMaxWidth(),verticalAlignment=Alignment.Vertical.CenterVertically){
                Text("ZAR PULSE",style=TextStyle(color=ColorProvider(accent),fontWeight=FontWeight.Bold,fontSize=(s.widgetFontSize+1).sp))
                Spacer(GlanceModifier.defaultWeight())
                Text(if(hasSource)"● LIVE" else "● NO SOURCE",
                    style=TextStyle(color=ColorProvider(if(hasSource)Color(0xFF35D98A) else muted),fontWeight=FontWeight.Bold,fontSize=9.sp))
                Text("  ↻",modifier=GlanceModifier.padding(horizontal=6.dp,vertical=3.dp).clickable(actionRunCallback<RefreshAction>()),
                    style=TextStyle(color=ColorProvider(primary),fontWeight=FontWeight.Bold,fontSize=18.sp))
            }
            Spacer(GlanceModifier.height(6.dp))

            if(!hasSource){
                Text("هیچ منبع فعالی تعریف نشده",style=TextStyle(color=ColorProvider(muted),fontSize=13.sp))
            }else{
                s.widgetAssets.take(rows).forEach{asset->
                    val q=snapshot.quoteFor(asset)
                    QuoteRow(q,s,primary,muted,accent)
                }
            }

            if(s.widgetShowTime){
                Spacer(GlanceModifier.height(5.dp))
                val footer=if(snapshot.updatedAt>0){
                    "آپدیت "+SimpleDateFormat("HH:mm:ss",Locale.getDefault()).format(Date(snapshot.updatedAt))
                }else "بدون داده"
                Text(footer,style=TextStyle(color=ColorProvider(muted),fontSize=9.sp))
            }
        }
    }

    @Composable
    private fun QuoteRow(q:Quote,s:SourceStore,primary:Color,muted:Color,accent:Color){
        Row(GlanceModifier.fillMaxWidth().padding(vertical=3.dp),verticalAlignment=Alignment.Vertical.CenterVertically){
            Column{
                Text(q.label,style=TextStyle(color=ColorProvider(muted),fontSize=(s.widgetFontSize-3).coerceAtLeast(9).sp))
                if(s.widgetShowSource&&q.source.isNotBlank())
                    Text(q.source,style=TextStyle(color=ColorProvider(muted),fontSize=8.sp))
            }
            Spacer(GlanceModifier.defaultWeight())
            if(s.widgetShowTrend&&q.direction!=0){
                Text(if(q.direction>0)"▲ " else "▼ ",style=TextStyle(
                    color=ColorProvider(if(q.direction>0)Color(0xFF35D98A) else Color(0xFFFF6B73)),
                    fontSize=(s.widgetFontSize-2).sp,fontWeight=FontWeight.Bold
                ))
            }
            Text(q.value?.let{NumberFormat.getNumberInstance(Locale.US).format(it)}?:"—",
                style=TextStyle(color=ColorProvider(if(q.value!=null)primary else muted),fontWeight=FontWeight.Bold,fontSize=s.widgetFontSize.sp))
        }
    }
}

class MarketWidgetReceiver:GlanceAppWidgetReceiver(){
    override val glanceAppWidget:GlanceAppWidget=MarketWidget()
    override fun onEnabled(context:Context){
        super.onEnabled(context)
        val s=SourceStore(context)
        if(s.refreshMode!="MANUAL" && s.hasAnyActiveSource()) MarketWorker.refreshNow(context)
    }
    override fun onUpdate(context:Context,appWidgetManager:AppWidgetManager,appWidgetIds:IntArray){
        super.onUpdate(context,appWidgetManager,appWidgetIds)
        val s=SourceStore(context)
        if(s.refreshMode!="MANUAL" && s.hasAnyActiveSource()) MarketWorker.refreshNow(context)
    }
}

class RefreshAction:ActionCallback{
    override suspend fun onAction(context:Context,glanceId:GlanceId,parameters:ActionParameters){
        MarketRepository(context).refresh()
    }
}
