package com.amirnourhan.zarpulse.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amirnourhan.zarpulse.data.*
import kotlinx.coroutines.*

@Composable internal fun DiscoveryPanel(id:String,initialUrl:String,onSelected:(SourceConfig)->Unit) {
    var url by remember { mutableStateOf(initialUrl) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<SourceDiscovery.Candidate>()) }
    var selected by remember { mutableStateOf<SourceDiscovery.Candidate?>(null) }
    var unit by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val scope=rememberCoroutineScope()
    LtrField(url,{url=it;results=emptyList();selected=null},"آدرس سایت · example.com")
    PremiumOutlinedField(query,{query=it;results=emptyList();selected=null},"نام دارایی یا فلز · دلار، آبشده، نقره ۹۹۹",Modifier.fillMaxWidth())
    GoldButton(if(busy) "در حال جستجوی سایت…" else "پیدا کردن قیمت",{
        busy=true;error="";selected=null;results=emptyList()
        scope.launch { try {
            results=withContext(Dispatchers.IO) { SourceDiscovery.discover(url,query) }
            if(results.isEmpty()) error="قیمت قابل تشخیص نیست؛ لینک صفحه دقیق‌تر را بدهید یا از بخش پیشرفته استفاده کنید. صفحات نیازمند ورود، کپچا یا JavaScript ممکن است قابل خواندن نباشند."
        } catch(e:CancellationException) { throw e } catch(e:Exception) { error="دریافت انجام نشد: ${e.message.orEmpty().take(120)}" } finally { busy=false } }
    },icon=Icons.Rounded.Search,enabled=!busy&&query.trim().length>=2&&url.isNotBlank())
    if(error.isNotBlank()) Text(error,color=Red,fontSize=12.sp)
    results.forEach { candidate->
        OutlinedButton({selected=candidate;unit=candidate.unit},Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                Text(candidate.title,color=Gold);Text(candidate.raw+" · "+candidate.unit.ifBlank { "واحد نامشخص؛ انتخاب لازم است" })
                Text(candidate.url,color=Muted,fontSize=10.sp,maxLines=2)
            }
        }
    }
    selected?.let { c->
        Text("انتخاب: ${c.title}",color=Gold)
        PremiumOutlinedField(unit,{unit=it},"واحد دقیق · تومان / گرم یا دلار / اونس",Modifier.fillMaxWidth())
        Text("نام و واحد را با صفحه منبع تطبیق دهید. دارایی متفاوت به‌صورت مستقل ذخیره می‌شود.",color=Muted,fontSize=11.sp)
        GoldButton("استفاده از این قیمت",{
            val base=unit.trim().replace("ریال","تومان")
            val asset=SourceDiscovery.asset(c.title,base)
            onSelected(c.copy(unit=unit.trim()).config(id,asset))
            selected=null;results=emptyList()
        },enabled=unit.trim().let { it.startsWith("تومان")||it.startsWith("ریال")||it.startsWith("دلار")||it.startsWith("یورو") })
    }
}
