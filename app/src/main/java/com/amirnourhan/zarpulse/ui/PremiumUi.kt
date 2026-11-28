package com.amirnourhan.zarpulse.ui
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.amirnourhan.zarpulse.data.*
import java.text.*
import java.util.*
val Gold=Color(0xFFE4BD67);val Gold2=Color(0xFFFFE6A3);val GoldSoft=Color(0xFF846435)
val Bg=Color(0xFF050809);val Bg2=Color(0xFF080D10);val SurfaceDeep=Color(0xFF0D1214);val SurfaceAlt=Color(0xFF141A1C);val SurfaceLift=Color(0xFF21231F)
val Stroke=Color(0xFF343A38);val Green=Color(0xFF38DC89);val Red=Color(0xFFFF747A);val Muted=Color(0xFF9DA5A5);val TextMain=Color(0xFFF5F4EE)
fun fmt(v:Long?)=v?.let { NumberFormat.getNumberInstance(Locale("fa")).format(it) } ?: "—"
fun priceFmt(v:Long?,decimals:Int=0)=v?.let { NumberFormat.getNumberInstance(Locale("fa")).format(java.math.BigDecimal.valueOf(it).movePointLeft(decimals)) } ?: "—"
fun timeLabel(t:Long)=if(t>0) SimpleDateFormat("HH:mm:ss",Locale("fa")).format(Date(t)) else "—"
fun assetIcon(a:String):ImageVector=when(a) { Assets.USD,Assets.USDT->Icons.Rounded.AttachMoney;Assets.EUR->Icons.Rounded.Euro;Assets.COIN_CASH,Assets.COIN_HAVALEH->Icons.Rounded.Toll;Assets.OUNCE->Icons.Rounded.Public;Assets.GOLD18->Icons.Rounded.Diamond;else->Icons.Rounded.StackedBarChart }
@Composable fun ScreenHeader(title:String,subtitle:String,live:Boolean=false) {
 Column(Modifier.fillMaxWidth().padding(top=12.dp,bottom=4.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
  Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) { Icon(Icons.Rounded.BarChart,null,tint=Gold,modifier=Modifier.size(29.dp));Spacer(Modifier.width(6.dp));Text("ZAR PULSE",color=Gold2,fontSize=23.sp,lineHeight=31.sp,fontWeight=FontWeight.Bold,letterSpacing=1.4.sp);Spacer(Modifier.weight(1f));if(live) InfoPill("داده معتبر",Green) else Text("GOLD & FX",color=Muted,fontSize=9.sp,lineHeight=12.sp) }
  Canvas(Modifier.fillMaxWidth().height(12.dp)) { repeat(5) { k->val p=Path();p.moveTo(0f,size.height*(.2f+k*.08f));p.cubicTo(size.width*.3f,size.height*2,size.width*.6f,-size.height,size.width,size.height*(.5f+k*.08f));drawPath(p,Gold.copy(alpha=.08f+k*.025f),style=DrawStroke(.7f)) } }
  if(title.isNotEmpty()) Text(title,color=TextMain,fontSize=22.sp,lineHeight=30.sp,fontWeight=FontWeight.Bold)
  if(subtitle.isNotEmpty()) Text(subtitle,color=Muted,fontSize=11.sp,lineHeight=15.sp)
 }
}
@Composable fun PremiumCard(modifier:Modifier=Modifier,accent:Boolean=false,content:@Composable ColumnScope.()->Unit) {
 val shape=RoundedCornerShape(20.dp)
 Column(modifier.fillMaxWidth().clip(shape).background(Brush.linearGradient(listOf(if(accent) Color(0xFF302719) else Color(0xFF202521),SurfaceDeep,Color(0xFF0B1012))))
  .border(1.dp,Brush.linearGradient(listOf(if(accent) Gold.copy(alpha=.85f) else GoldSoft.copy(alpha=.65f),Stroke.copy(alpha=.5f),if(accent) GoldSoft else Stroke)),shape).padding(14.dp),verticalArrangement=Arrangement.spacedBy(9.dp),content=content)
}
@Composable fun GoldCard(content:@Composable ColumnScope.()->Unit)=PremiumCard(accent=true,content=content)
@Composable fun DarkCard(content:@Composable ColumnScope.()->Unit)=PremiumCard(content=content)
@Composable fun SectionTitle(title:String,icon:ImageVector=Icons.Rounded.Layers) { Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) { Icon(icon,null,tint=Gold,modifier=Modifier.size(22.dp));Text(title,color=TextMain,fontWeight=FontWeight.Bold,fontSize=15.sp,lineHeight=20.sp) } }
@Composable fun InfoPill(text:String,color:Color=Gold,icon:ImageVector?=null) { Row(Modifier.clip(RoundedCornerShape(8.dp)).background(color.copy(alpha=.08f)).border(.7.dp,color.copy(alpha=.4f),RoundedCornerShape(8.dp)).padding(horizontal=7.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)) { if(icon!=null) Icon(icon,null,tint=color,modifier=Modifier.size(13.dp));Text(text,color=color,fontSize=10.sp,lineHeight=14.sp,maxLines=1) } }
@Composable fun IconBubble(icon:ImageVector,tint:Color=Gold) { Icon(icon,null,tint=tint,modifier=Modifier.size(26.dp)) }
@Composable fun ZarBottomNav(selected:Int,onSelect:(Int)->Unit) {
 val entries=listOf("بازار" to Icons.Rounded.BarChart,"نمودار" to Icons.Rounded.ShowChart,"هشدارها" to Icons.Rounded.NotificationsNone,"محاسبه" to Icons.Rounded.Calculate,"تنظیمات" to Icons.Rounded.Settings)
 Row(Modifier.fillMaxWidth().background(Bg2).navigationBarsPadding().padding(7.dp),horizontalArrangement=Arrangement.spacedBy(3.dp)) { entries.forEachIndexed { i,(label,icon)->val active=i==selected;val shape=RoundedCornerShape(17.dp)
  Column(Modifier.weight(1f).clip(shape).background(Brush.verticalGradient(if(active) listOf(Color(0xFF654A21),Color(0xFF211D15)) else listOf(Bg2,Bg2))).border(if(active) 1.dp else 0.dp,if(active) GoldSoft else Color.Transparent,shape).clickable { onSelect(i) }.padding(vertical=10.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)) { Icon(icon,label,tint=if(active) Gold2 else Muted,modifier=Modifier.size(25.dp));Text(label,color=if(active) Gold2 else Muted,fontSize=10.sp,lineHeight=14.sp,fontWeight=if(active) FontWeight.Bold else FontWeight.Normal) }
 } }
}
@Composable fun PremiumOutlinedField(value:String,onValueChange:(String)->Unit,label:String,modifier:Modifier=Modifier,singleLine:Boolean=true) { OutlinedTextField(value,onValueChange,modifier=modifier,label={Text(label,fontSize=12.sp,lineHeight=16.sp)},singleLine=singleLine,shape=RoundedCornerShape(13.dp)) }
@Composable fun GoldButton(text:String,onClick:()->Unit,modifier:Modifier=Modifier,icon:ImageVector=Icons.Rounded.Check,enabled:Boolean=true) { Button(onClick,modifier.fillMaxWidth().heightIn(min=48.dp),enabled=enabled,shape=RoundedCornerShape(14.dp),colors=ButtonDefaults.buttonColors(containerColor=Gold,contentColor=Color(0xFF1B160C))) { Icon(icon,null,Modifier.size(20.dp));Spacer(Modifier.width(7.dp));Text(text,fontWeight=FontWeight.Bold,fontSize=14.sp,lineHeight=19.sp) } }
@Composable fun ToggleLine(label:String,checked:Boolean,onChange:(Boolean)->Unit) { Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) { Text(label,color=TextMain,fontSize=13.sp,lineHeight=18.sp,modifier=Modifier.weight(1f));Switch(checked,onChange,modifier=Modifier.height(38.dp)) } }
@Composable fun GoldBars(modifier:Modifier=Modifier) { Canvas(modifier) {
 drawRect(Brush.radialGradient(listOf(Gold.copy(alpha=.24f),Color.Transparent),center=Offset(size.width*.5f,size.height*.6f),radius=size.width*.65f))
 fun bar(x:Float,y:Float,w:Float,h:Float) { val p=Path().apply { moveTo(x+w*.22f,y);lineTo(x+w*.83f,y);lineTo(x+w,y+h);lineTo(x,y+h);close() };drawPath(p,Brush.linearGradient(listOf(Color(0xFF5B350B),Gold2,Color(0xFFB87D23),Gold),Offset(x,y),Offset(x+w,y+h)));drawPath(p,Gold2.copy(alpha=.8f),style=DrawStroke(1.2f));drawLine(Color(0xFF815018),Offset(x+w*.22f,y),Offset(x+w*.3f,y+h),1.2f) }
 bar(size.width*.08f,size.height*.55f,size.width*.45f,size.height*.31f);bar(size.width*.48f,size.height*.5f,size.width*.43f,size.height*.36f);bar(size.width*.24f,size.height*.17f,size.width*.5f,size.height*.5f)
} }
