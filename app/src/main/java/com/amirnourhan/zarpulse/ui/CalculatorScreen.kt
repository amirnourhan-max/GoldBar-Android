package com.amirnourhan.zarpulse.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.amirnourhan.zarpulse.data.MarketSnapshot
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CalculatorScreen(snapshot:MarketSnapshot,padding:PaddingValues){
    var weight by remember{ mutableStateOf("") }
    var purity by remember{ mutableStateOf("750") }
    var price18 by remember{ mutableStateOf(snapshot.gold18.value?.toString().orEmpty()) }

    val w=weight.toDoubleOrNull()?:0.0
    val p=purity.toDoubleOrNull()?:750.0
    val base18=price18.toDoubleOrNull()?:0.0
    val fraction=if(p<=24.0) p/24.0 else p/1000.0
    val pure24=if(base18>0) base18/.75 else 0.0
    val value=w*fraction*pure24
    val eq18=if(fraction>0) w*fraction/.75 else 0.0

    LazyColumn(
        Modifier.fillMaxSize().background(Bg).padding(padding).padding(horizontal=14.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp)
    ){
        item{ ScreenHeader("محاسبه ارزش طلا","محاسبه سریع بر اساس وزن، عیار و قیمت روز") }
        item{
            DarkCard{
                OutlinedTextField(weight,{weight=it},label={Text("وزن (گرم)")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(purity,{purity=it},label={Text("عیار؛ مثال 750 یا 18")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(price18,{price18=it.filter(Char::isDigit)},label={Text("قیمت یک گرم طلای ۱۸")},modifier=Modifier.fillMaxWidth())
            }
        }
        item{
            GoldCard{
                SectionTitle("ارزش تقریبی","◇")
                Text(formatMoney(value),color=TextMain,fontWeight=FontWeight.Black,fontSize=34.sp)
                Text("معادل وزن ۱۸ عیار: "+String.format(Locale.US,"%.3f",eq18)+" گرم",color=Green)
                Text("محاسبه بدون اجرت، مالیات و سود فروشنده است.",color=Muted,fontSize=12.sp)
            }
        }
        item{
            DarkCard{
                SectionTitle("تبدیل و مقادیر سریع","↔")
                Text("18K (750)    24K (999)    750 خلوص    مثقال 4.608g",color=Gold,fontWeight=FontWeight.Bold)
            }
        }
        item{ Spacer(Modifier.height(12.dp)) }
    }
}
private fun formatMoney(v:Double)=NumberFormat.getNumberInstance(Locale.US).format(v.toLong())+" تومان"
