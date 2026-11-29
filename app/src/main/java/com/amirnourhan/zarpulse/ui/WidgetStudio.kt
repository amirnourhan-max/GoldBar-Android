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

@Composable fun WidgetStudio(store:SourceStore,onChanged:()->Unit) {
 val context=LocalContext.current;var o by remember { mutableStateOf(store.widgetOptions()) };var saved by remember { mutableStateOf(false) };val quotes=WidgetRenderer.quotes(context,o)
 Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
  Text("پیش‌نمایش زنده · همان رسم ویجت اصلی",color=Gold,fontSize=12.sp,lineHeight=16.sp)
  BoxWithConstraints(Modifier.fillMaxWidth()) { val width=(maxWidth.value*2).toInt();val height=(55+o.assets.take(o.rows).size*90).coerceAtLeast(150)*2;val bitmap=remember(o,quotes,width) { WidgetRenderer.render(context,o,quotes,width,height) }
   Box { Image(bitmap.asImageBitmap(),"پیش‌نمایش واقعی ویجت",Modifier.fillMaxWidth().height((height/2).dp));if(o.showRefresh) Icon(Icons.Rounded.Refresh,"بروزرسانی ویجت",tint=Color(WidgetRenderer.color(o.accent,0xffe4bd67.toInt())),modifier=Modifier.align(Alignment.BottomEnd).padding(12.dp).size(21.dp)) }
  }
  PremiumCard { SectionTitle("محتوای ویجت",Icons.Rounded.Widgets)
   LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) { items((Assets.all+store.loadSources().map { it.asset }).distinct().filter { it!=Assets.COIN_HAVALEH }) { a->FilterChip(a in o.assets,{o=o.copy(assets=if(a in o.assets) o.assets-a else o.assets+a);saved=false},label={Text(Assets.label(a))}) } }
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
