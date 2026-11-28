package com.amirnourhan.zarpulse.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.amirnourhan.zarpulse.data.*
@Composable fun CalculatorScreen(snapshot:MarketSnapshot,padding:PaddingValues) {
 var weight by rememberSaveable { mutableStateOf("") };var purity by rememberSaveable { mutableStateOf("750") };var price by rememberSaveable { mutableStateOf(snapshot.gold18.value?.toString().orEmpty()) };var mithqal by rememberSaveable { mutableStateOf(false) }
 val result=GoldCalculator.calculate(weight,purity,price,mithqal)
 LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal=14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
  item { ScreenHeader("محاسبه ارزش طلا","محاسبه بر اساس وزن، خلوص و قیمت یک گرم طلای ۱۸") }
  item { PremiumCard { SectionTitle("اطلاعات طلا",Icons.Rounded.Calculate);PremiumOutlinedField(weight,{weight=it},if(mithqal) "وزن (مثقال صیرفی)" else "وزن (گرم)",Modifier.fillMaxWidth());PremiumOutlinedField(purity,{purity=it},"عیار / خلوص (۱۸ یا ۷۵۰)",Modifier.fillMaxWidth());PremiumOutlinedField(price,{price=it},"قیمت هر گرم طلای ۱۸ · تومان",Modifier.fillMaxWidth()) } }
  item { GoldCard { SectionTitle("ارزش تقریبی",Icons.Rounded.Layers)
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(result?.value?.let { java.text.NumberFormat.getNumberInstance(java.util.Locale("fa")).format(it) } ?: "—",fontSize=31.sp,lineHeight=42.sp,fontWeight=FontWeight.Bold);Text("تومان",color=Muted,fontSize=12.sp,lineHeight=16.sp) };GoldBars(Modifier.size(88.dp)) }
   HorizontalDivider(color=GoldSoft);Text("وزن معادل ۱۸ عیار: ${result?.equivalent18?.setScale(3,java.math.RoundingMode.HALF_UP)?.toPlainString() ?: "—"} گرم",color=Green,fontSize=14.sp,lineHeight=19.sp)
   Text("اجرت، سود و مالیات در این محاسبه لحاظ نشده است.",color=Muted,fontSize=11.sp,lineHeight=15.sp)
   if(weight.isNotEmpty()&&price.isNotEmpty()&&result==null) Text("وزن، قیمت و عیار معتبر وارد کنید.",color=Red,fontSize=12.sp,lineHeight=16.sp)
  } }
  item { PremiumCard { SectionTitle("تبدیل و مقادیر سریع",Icons.Rounded.SwapHoriz)
   LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) { items(listOf("18K" to "18","24K" to "24","750" to "750","740" to "740","999" to "999")) { (l,v)->FilterChip(purity==v,{purity=v},label={Text(l)}) } }
   ToggleLine("ورودی وزن به مثقال",mithqal){mithqal=it};Text("۱ مثقال صیرفی = ۴٫۶۰۸۳ گرم · ۲۴K = خلوص نظری ۱۰۰۰؛ ۹۹۹ جداست.",color=Muted,fontSize=11.sp,lineHeight=15.sp)
  } }
  item { Spacer(Modifier.height(8.dp)) }
 }
}
