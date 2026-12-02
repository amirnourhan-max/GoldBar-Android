package com.amirnourhan.zarpulse.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.amirnourhan.zarpulse.data.*
import kotlinx.coroutines.*
import java.net.URI
import java.util.UUID

@Composable internal fun SiteEditor(existing:SiteSource?,onDismiss:()->Unit,onSave:(SiteSource)->Unit) {
 val id=remember { existing?.id ?: UUID.randomUUID().toString() }
 var url by remember { mutableStateOf(existing?.url ?: "") }
 var name by remember { mutableStateOf(existing?.name ?: "") }
 var scan by remember { mutableStateOf<SiteDiscovery.Scan?>(null) }
 var selected by remember { mutableStateOf(emptyMap<String,SiteDiscovery.Match>()) }
 var expanded by remember { mutableStateOf(false) }
 var busy by remember { mutableStateOf(false) };var error by remember { mutableStateOf("") }
 val scope=rememberCoroutineScope()
 Dialog(onDismissRequest=onDismiss) { Surface(shape=androidx.compose.foundation.shape.RoundedCornerShape(24.dp),color=SurfaceDeep) {
  Column(Modifier.fillMaxWidth().heightIn(max=720.dp).padding(16.dp).verticalScroll(rememberScrollState()).imePadding(),verticalArrangement=Arrangement.spacedBy(9.dp)) {
   SectionTitle("یک سایت، همهٔ قیمت‌ها",Icons.Rounded.Language)
   Text("دارایی‌ها و واحدها خودکار شناسایی و به کارت درست متصل می‌شوند.",color=Muted,fontSize=12.sp)
   LtrField(url,{url=it;scan=null;selected=emptyMap()},"آدرس سایت · https://www.tgju.org")
   GoldButton(if(busy) "در حال شناسایی…" else "شناسایی خودکار قیمت‌ها",{
    busy=true;error="";scan=null;selected=emptyMap()
    val requested=url
    scope.launch { try {
     val result=withContext(Dispatchers.IO) { SiteDiscovery.scan(requested) }
     if(url==requested) { scan=result;selected=result.automatic;if(name.isBlank()) name=URI(SourceDiscovery.url(requested)).host.removePrefix("www.") }
    } catch(e:CancellationException) { throw e } catch(e:Exception) { error=e.message.orEmpty().take(220) } finally { busy=false } }
   },enabled=!busy&&url.isNotBlank(),icon=Icons.Rounded.Search)
   if(error.isNotBlank()) Text(error,color=Red,fontSize=12.sp)
   scan?.let { result ->
    PremiumOutlinedField(name,{name=it},"نام سایت",Modifier.fillMaxWidth())
    Text("${selected.size} دارایی آمادهٔ اتصال",color=Green)
    if(result.notice.isNotBlank()) Text(result.notice,color=Gold,fontSize=11.sp)
    TextButton({expanded=!expanded}) { Text(if(expanded) "نمایش دارایی‌های اصلی" else "همهٔ ${result.groups.size} دارایی یافت‌شده") }
    result.groups.filter { (a,_)->expanded||a in SiteDiscovery.dashboard||a in selected }.forEach { (asset,matches)->
     PremiumCard {
      Text(Assets.label(asset),color=Gold)
      if(matches.size>1) Text("چند قیمت یافت شد؛ گزینهٔ درست را انتخاب کنید",color=Gold,fontSize=11.sp)
      matches.forEach { match->
       Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
        Checkbox(selected[asset]==match,{ checked->selected=if(checked) selected+(asset to match) else selected-asset })
        Column(Modifier.weight(1f)) { Text(match.config.expectedLabel,fontSize=12.sp);Text("${priceFmt(match.value,Assets.decimals(asset))} · ${Assets.unit(asset)}",fontSize=12.sp);Text(match.config.url,color=Muted,fontSize=9.sp,maxLines=1) }
       }
      }
     }
    }
    val missing=SiteDiscovery.dashboard.filter { it !in result.groups }
    if(missing.isNotEmpty()) Text("در این سایت پیدا نشد: "+missing.joinToString("، ") { Assets.label(it) },color=Muted,fontSize=11.sp)
    Text("قیمت‌های هم‌واحد هر دارایی از سایت‌های فعال تجمیع می‌شوند. موارد انتخاب‌نشده وارد محاسبه نمی‌شوند.",color=Muted,fontSize=11.sp)
    GoldButton("ذخیره و دریافت قیمت‌ها",{onSave(SiteSource(id,name.trim(),SourceDiscovery.url(url),SiteDiscovery.bind(id,selected.values.toList()),existing?.enabled ?: true,existing?.includeInAverage ?: true,existing?.weight ?: 1.0,existing?.priority ?: 10))},enabled=selected.isNotEmpty()&&name.isNotBlank())
   }
   TextButton(onDismiss,Modifier.fillMaxWidth()) { Text("بستن") }
  }
 } }
}
