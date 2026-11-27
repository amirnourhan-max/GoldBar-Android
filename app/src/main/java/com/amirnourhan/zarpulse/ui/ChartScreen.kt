package com.amirnourhan.zarpulse.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.amirnourhan.zarpulse.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max

private data class ChartRange(val label:String,val millis:Long)

@Composable
fun ChartScreen(padding: PaddingValues) {
    val context=LocalContext.current
    val db=remember { PriceHistoryDb(context) }
    var asset by remember { mutableStateOf(Assets.ABSHODEH) }
    val ranges=listOf(
        ChartRange("1h",3600000L),ChartRange("6h",21600000L),ChartRange("24h",86400000L),
        ChartRange("7d",604800000L),ChartRange("30d",2592000000L)
    )
    var range by remember { mutableIntStateOf(2) }
    var points by remember { mutableStateOf(emptyList<PricePoint>()) }

    LaunchedEffect(asset,range) {
        points=withContext(Dispatchers.IO){ db.query(asset,System.currentTimeMillis()-ranges[range].millis) }
    }

    LazyColumn(
        Modifier.fillMaxSize().background(Bg).padding(padding).padding(horizontal=14.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp)
    ){
        item { ScreenHeader("نمودار قیمت","بررسی روند قیمت و تحلیل تغییرات بازار") }
        item {
            LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                items(listOf(Assets.ABSHODEH,Assets.GOLD18,Assets.USD,Assets.COIN_CASH,Assets.USDT)){ key ->
                    FilterChip(
                        selected=asset==key,onClick={asset=key},
                        label={Text(Assets.label(key))},
                        colors=FilterChipDefaults.filterChipColors(
                            selectedContainerColor=Gold.copy(alpha=.22f),
                            selectedLabelColor=Gold
                        )
                    )
                }
            }
        }
        item {
            LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                items(ranges.indices.toList()){ i ->
                    FilterChip(selected=range==i,onClick={range=i},label={Text(ranges[i].label)})
                }
            }
        }
        item {
            GoldCard {
                SectionTitle(Assets.label(asset),"⌁")
                if(points.size<2){
                    Text("برای این بازه هنوز داده کافی ذخیره نشده است.",color=Muted)
                    Spacer(Modifier.height(220.dp))
                } else {
                    PriceChart(points)
                    val low=points.minOf{it.value}
                    val high=points.maxOf{it.value}
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                        Text("کمینه "+fmt(low),color=Red,fontSize=12.sp)
                        Text("بیشینه "+fmt(high),color=Green,fontSize=12.sp)
                    }
                }
            }
        }
        item {
            DarkCard {
                SectionTitle("خلاصه بازه","▥")
                if(points.isNotEmpty()){
                    val last=points.last().value
                    val first=points.first().value
                    val diff=last-first
                    Text("قیمت فعلی  "+fmt(last),color=TextMain,fontWeight=FontWeight.Black,fontSize=24.sp)
                    Text("تغییر بازه  "+(if(diff>=0) "+" else "")+fmt(diff),color=if(diff>=0) Green else Red)
                } else Text("داده‌ای برای نمایش نیست.",color=Muted)
            }
        }
    }
}

@Composable
private fun PriceChart(points:List<PricePoint>){
    val min=points.minOf{it.value}.toFloat()
    val maxV=points.maxOf{it.value}.toFloat()
    val span=max(1f,maxV-min)
    Canvas(Modifier.fillMaxWidth().height(250.dp)){
        val path=Path()
        points.forEachIndexed{ i,p ->
            val x=if(points.size==1) 0f else size.width*i/(points.size-1f)
            val y=size.height-((p.value.toFloat()-min)/span)*size.height
            if(i==0) path.moveTo(x,y) else path.lineTo(x,y)
        }
        drawPath(path,Green,style=Stroke(4f))
        val y=size.height-((points.last().value.toFloat()-min)/span)*size.height
        drawCircle(Gold,7f,Offset(size.width,y))
    }
}
private fun fmt(v:Long)=NumberFormat.getNumberInstance(Locale.US).format(v)
