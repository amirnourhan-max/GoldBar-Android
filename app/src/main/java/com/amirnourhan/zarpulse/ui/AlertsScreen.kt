package com.amirnourhan.zarpulse.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.amirnourhan.zarpulse.data.*
import java.text.NumberFormat
import java.util.Locale

@Composable
fun AlertsScreen(snapshot:MarketSnapshot,padding:PaddingValues){
    val context=LocalContext.current
    val store=remember{ AlertStore(context) }
    var rules by remember{ mutableStateOf(store.load()) }

    LazyColumn(
        Modifier.fillMaxSize().background(Bg).padding(padding).padding(horizontal=14.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp)
    ){
        item{ ScreenHeader("هشدارها","مدیریت هشدارهای قیمتی دارایی‌ها") }
        item{
            GoldCard{
                SectionTitle("خلاصه هشدارها","♢")
                Text(rules.count{it.enabled}.toString()+" فعال   •   "+rules.count{!it.enabled}.toString()+" غیرفعال",
                    color=TextMain,fontWeight=FontWeight.Black)
            }
        }
        items(rules){ rule ->
            DarkCard{
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                    Switch(checked=rule.enabled,onCheckedChange={
                        store.update(rule.copy(enabled=it)); rules=store.load()
                    })
                    Text(
                        (if(rule.above) "بالاتر از " else "پایین‌تر از ")+NumberFormat.getNumberInstance(Locale.US).format(rule.target),
                        color=if(rule.above) Green else Red,modifier=Modifier.weight(1f)
                    )
                    Text(Assets.label(rule.asset),color=TextMain,fontWeight=FontWeight.Bold)
                }
            }
        }
        item{
            Button(
                onClick={
                    val base=snapshot.gold18.value?:0L
                    if(base>0){ store.add(Assets.GOLD18,true,base); rules=store.load() }
                },
                modifier=Modifier.fillMaxWidth(),
                colors=ButtonDefaults.buttonColors(containerColor=Gold,contentColor=androidx.compose.ui.graphics.Color.Black)
            ){ Text("+ هشدار جدید",fontWeight=FontWeight.Bold) }
        }
    }
}
