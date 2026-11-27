package com.amirnourhan.zarpulse.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.glance.appwidget.updateAll
import com.amirnourhan.zarpulse.data.*
import com.amirnourhan.zarpulse.widget.MarketWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale

@Composable
fun SettingsScreen(onChanged:()->Unit,padding:PaddingValues){
    val context=LocalContext.current
    val sourceStore=remember{ SourceStore(context) }
    val marketStore=remember{ MarketStore(context) }
    val scope=rememberCoroutineScope()

    var tab by remember{ mutableStateOf("SOURCES") }
    var sources by remember{ mutableStateOf(sourceStore.loadSources()) }
    var editing by remember{ mutableStateOf<SourceConfig?>(null) }
    var justEnabled by remember { mutableStateOf(sourceStore.justEnabled) }
    var justUrl by remember { mutableStateOf(sourceStore.justUrl) }
    var talaEnabled by remember { mutableStateOf(sourceStore.talaEnabled) }
    var talaUrl by remember { mutableStateOf(sourceStore.talaUrl) }

    LazyColumn(
        Modifier.fillMaxSize().background(Bg).padding(padding).padding(horizontal=14.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp)
    ){
        item{ ScreenHeader("تنظیمات","مدیریت منابع، تجمیع داده و شخصی‌سازی") }
        item{
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                FilterChip(selected=tab=="SOURCES",onClick={tab="SOURCES"},label={Text("منابع")},modifier=Modifier.weight(1f))
                FilterChip(selected=tab=="WIDGET",onClick={tab="WIDGET"},label={Text("استودیوی ویجت")},modifier=Modifier.weight(1f))
            }
        }

        if(tab=="SOURCES"){
            item{
                GoldCard{
                    SectionTitle("منابع داخلی","◆")
                    SourceToggleRow("JUST / Telegram",justEnabled){justEnabled=it}
                    OutlinedTextField(justUrl,{justUrl=it},label={Text("لینک JUST")},modifier=Modifier.fillMaxWidth())
                    HorizontalDivider(color=GoldSoft.copy(alpha=.25f))
                    SourceToggleRow("Tala.ir API",talaEnabled){talaEnabled=it}
                    OutlinedTextField(talaUrl,{talaUrl=it},label={Text("Endpoint Tala")},modifier=Modifier.fillMaxWidth())
                    var key by remember{ mutableStateOf(marketStore.talaApiKey) }
                    OutlinedTextField(key,{key=it},label={Text("x-api-key")},modifier=Modifier.fillMaxWidth(),visualTransformation=PasswordVisualTransformation())
                    Button(onClick={
                        sourceStore.justEnabled=justEnabled
                        sourceStore.justUrl=justUrl
                        sourceStore.talaEnabled=talaEnabled
                        sourceStore.talaUrl=talaUrl
                        marketStore.talaApiKey=key
                        MarketStore(context).clear()
                        MarketWorker.refreshNow(context)
                        onChanged()
                    },modifier=Modifier.fillMaxWidth()){Text("ذخیره منابع و تست")}
                }
            }

            item{
                AggregationCard(sourceStore)
            }

            item{
                GoldCard{
                    SectionTitle("منابع سفارشی","＋")
                    Text("برای یک دارایی می‌توانی چند منبع تعریف کنی و در تجمیع شرکت بدهی.",color=Muted,fontSize=12.sp)
                    Button(
                        onClick={editing=SourceStore.newSource()},
                        colors=ButtonDefaults.buttonColors(containerColor=Gold,contentColor=androidx.compose.ui.graphics.Color.Black),
                        modifier=Modifier.fillMaxWidth()
                    ){Text("+ افزودن منبع",fontWeight=FontWeight.Bold)}
                }
            }

            items(sources,key={it.id}){ source ->
                val health=sourceStore.health(source.id)
                DarkCard{
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                        Column(Modifier.weight(1f)){
                            Text(source.name,color=TextMain,fontWeight=FontWeight.Bold,fontSize=17.sp)
                            Text(Assets.label(source.asset)+" • "+if(source.includeInAverage)"در تجمیع" else "فقط مانیتور",color=Muted,fontSize=11.sp)
                        }
                        Text(if(health.ok)"● سالم" else "● خاموش/خطا",color=if(health.ok)Green else Red)
                    }
                    if(health.checkedAt>0) Text("آخرین مقدار: "+(health.lastValue?.let{NumberFormat.getNumberInstance(Locale.US).format(it)}?:"—")+" • "+health.latencyMs+" ms",color=Muted,fontSize=11.sp)
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        TextButton(onClick={editing=source}){Text("ویرایش")}
                        TextButton(onClick={sourceStore.delete(source.id);sources=sourceStore.loadSources();MarketStore(context).clear();onChanged()}){Text("حذف",color=Red)}
                    }
                }
            }

            item{
                Button(
                    onClick={MarketStore(context).clear();scope.launch{MarketWidget().updateAll(context)};onChanged()},
                    modifier=Modifier.fillMaxWidth(),
                    colors=ButtonDefaults.buttonColors(containerColor=Red.copy(alpha=.18f),contentColor=Red)
                ){Text("پاک کردن Cache قیمت‌ها")}
            }
        } else {
            item{ WidgetStudio(sourceStore,onChanged) }
        }
    }

    editing?.let{ src ->
        SourceEditorDialog(src,onDismiss={editing=null},onSave={saved->
            sourceStore.upsert(saved);sources=sourceStore.loadSources();editing=null;MarketStore(context).clear();MarketWorker.refreshNow(context);onChanged()
        })
    }
}

@Composable
private fun AggregationCard(store:SourceStore){
    var method by remember{ mutableStateOf(store.aggregationMethod) }
    var outlier by remember{ mutableStateOf(store.outlierPercent.toString()) }
    GoldCard{
        SectionTitle("تنظیمات تجمیع قیمت","◉")
        LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){
            items(listOf("SMART","MEAN","MEDIAN","WEIGHTED")){ m ->
                FilterChip(selected=method==m,onClick={method=m;store.aggregationMethod=m},label={Text(
                    when(m){"MEAN"->"میانگین";"MEDIAN"->"میانه";"WEIGHTED"->"وزنی";else->"هوشمند"}
                )})
            }
        }
        OutlinedTextField(outlier,{outlier=it},label={Text("حذف داده پرت (%)")},modifier=Modifier.fillMaxWidth())
        Button(onClick={outlier.toDoubleOrNull()?.let{store.outlierPercent=it}},modifier=Modifier.fillMaxWidth()){Text("اعمال")}
    }
}

@Composable
private fun WidgetStudio(store:SourceStore,onChanged:()->Unit){
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    var assets by remember{ mutableStateOf(store.widgetAssets) }
    var theme by remember{ mutableStateOf(store.widgetTheme) }
    var accent by remember{ mutableStateOf(store.widgetAccent) }
    var radius by remember{ mutableFloatStateOf(store.widgetRadius.toFloat()) }
    var opacity by remember{ mutableFloatStateOf(store.widgetOpacity.toFloat()) }
    var font by remember{ mutableIntStateOf(store.widgetFontSize) }
    var showSource by remember{ mutableStateOf(store.widgetShowSource) }
    var showTime by remember{ mutableStateOf(store.widgetShowTime) }
    var showTrend by remember{ mutableStateOf(store.widgetShowTrend) }
    var mode by remember{ mutableStateOf(store.refreshMode) }
    var amount by remember{ mutableStateOf(if(store.refreshSeconds%60L==0L)(store.refreshSeconds/60L).toString() else store.refreshSeconds.toString()) }
    var unit by remember{ mutableStateOf(if(store.refreshSeconds%60L==0L)"MIN" else "SEC") }

    GoldCard{
        SectionTitle("استودیوی ویجت","▣")
        Text("پیش‌نمایش زنده",color=Gold,fontWeight=FontWeight.Bold)
        DarkCard{
            Text("ZAR PULSE",color=Gold,fontWeight=FontWeight.Black,fontSize=20.sp)
            Text(assets.firstOrNull()?.let{Assets.label(it)}?:"بدون آیتم",color=TextMain,fontWeight=FontWeight.Bold,fontSize=18.sp)
            Text("12,345,678",color=TextMain,fontWeight=FontWeight.Black,fontSize=30.sp)
            if(showSource) Text("منبع: Preview",color=Muted,fontSize=11.sp)
            if(showTrend) Text("↗ +0.81%",color=Green,fontWeight=FontWeight.Bold)
        }

        SectionTitle("انتخاب موارد نمایش","▦")
        LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){
            items(Assets.all){ a ->
                FilterChip(selected=a in assets,onClick={
                    assets=if(a in assets) assets.filterNot{it==a} else if(assets.size<4) assets+a else assets
                },label={Text(Assets.label(a))})
            }
        }

        SectionTitle("حالت نمایش","◐")
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
            listOf("AMOLED","DARK","LIGHT").forEach{ t ->
                FilterChip(selected=theme==t,onClick={theme=t},label={Text(t)})
            }
        }

        SectionTitle("رنگ تأکیدی","●")
        LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){
            items(listOf("GOLD","GREEN","BLUE","CYAN","PURPLE","RED")){ c ->
                FilterChip(selected=accent==c,onClick={accent=c},label={Text(c)})
            }
        }

        Text("گردی گوشه‌ها: "+radius.toInt()+" px",color=TextMain)
        Slider(radius,{radius=it},valueRange=0f..40f)
        Text("شفافیت: "+opacity.toInt()+"%",color=TextMain)
        Slider(opacity,{opacity=it},valueRange=30f..100f)

        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            Text("اندازه فونت",color=TextMain,modifier=Modifier.weight(1f))
            TextButton(onClick={if(font>11)font--}){Text("−")}
            Text(font.toString(),color=Gold,fontWeight=FontWeight.Bold)
            TextButton(onClick={if(font<24)font++}){Text("+")}
        }

        ToggleLine("نمایش نام منبع",showSource){showSource=it}
        ToggleLine("نمایش زمان بروزرسانی",showTime){showTime=it}
        ToggleLine("نمایش فلش روند قیمت",showTrend){showTrend=it}

        SectionTitle("رفتار بروزرسانی","↻")
        LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){
            items(listOf("MANUAL","INTERVAL","CHANGE")){ m ->
                FilterChip(selected=mode==m,onClick={mode=m},label={Text(
                    when(m){"MANUAL"->"دستی";"CHANGE"->"فقط با تغییر قیمت";else->"زمان دلخواه"}
                )})
            }
        }

        if(mode!="MANUAL"){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                OutlinedTextField(amount,{amount=it.filter(Char::isDigit)},label={Text("زمان")},modifier=Modifier.weight(1f))
                FilterChip(selected=unit=="SEC",onClick={unit="SEC"},label={Text("ثانیه")})
                FilterChip(selected=unit=="MIN",onClick={unit="MIN"},label={Text("دقیقه")})
            }
            Text("حداقل ۵ ثانیه. بازه‌های زیر ۱۵ دقیقه با سرویس زنده اجرا می‌شوند.",color=Muted,fontSize=11.sp)
        }

        Button(
            onClick={
                store.widgetAssets=assets;store.widgetTheme=theme;store.widgetAccent=accent
                store.widgetRadius=radius.toInt();store.widgetOpacity=opacity.toInt();store.widgetFontSize=font
                store.widgetShowSource=showSource;store.widgetShowTime=showTime;store.widgetShowTrend=showTrend
                store.refreshMode=mode
                val n=amount.toLongOrNull()?:1L
                store.refreshSeconds=if(unit=="MIN")n*60L else n
                RefreshController.apply(context)
                scope.launch{MarketWidget().updateAll(context)}
                onChanged()
            },
            modifier=Modifier.fillMaxWidth(),
            colors=ButtonDefaults.buttonColors(containerColor=Gold,contentColor=androidx.compose.ui.graphics.Color.Black)
        ){Text("✓ ذخیره و اعمال تنظیمات",fontWeight=FontWeight.Black)}
    }
}

@Composable
private fun SourceToggleRow(label:String,checked:Boolean,onChange:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        Text(label,color=TextMain,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
        Switch(checked=checked,onCheckedChange=onChange)
    }
}
@Composable
private fun ToggleLine(label:String,checked:Boolean,onChange:(Boolean)->Unit)=SourceToggleRow(label,checked,onChange)

@Composable
private fun SourceEditorDialog(source:SourceConfig,onDismiss:()->Unit,onSave:(SourceConfig)->Unit){
    var name by remember(source.id){mutableStateOf(source.name)}
    var asset by remember(source.id){mutableStateOf(source.asset)}
    var url by remember(source.id){mutableStateOf(source.url)}
    var regex by remember(source.id){mutableStateOf(source.regex)}
    var enabled by remember(source.id){mutableStateOf(source.enabled)}
    var include by remember(source.id){mutableStateOf(source.includeInAverage)}
    var username by remember(source.id){mutableStateOf(source.username)}
    var password by remember(source.id){mutableStateOf(source.password)}
    var apiKey by remember(source.id){mutableStateOf(source.apiKey)}
    var useLogin by remember(source.id){mutableStateOf(source.useLogin)}
    var useOtp by remember(source.id){mutableStateOf(source.useSmsOtp)}
    var otp by remember(source.id){mutableStateOf(source.otpCode)}
    var result by remember{mutableStateOf("")}
    val scope=rememberCoroutineScope()

    fun current()=source.copy(
        name=name.ifBlank{"منبع"},asset=asset,url=url.trim(),regex=regex,enabled=enabled,includeInAverage=include,
        useLogin=useLogin,username=username,password=password,apiKey=apiKey,useSmsOtp=useOtp,otpCode=otp
    )

    Dialog(onDismissRequest=onDismiss){
        Surface(shape=RoundedCornerShape(26.dp),color=SurfaceDeep){
            Column(Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
                Text("ویرایش منبع",color=Gold,fontWeight=FontWeight.Black,fontSize=22.sp)
                OutlinedTextField(name,{name=it},label={Text("نام")},modifier=Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){items(Assets.all){a->FilterChip(selected=asset==a,onClick={asset=a},label={Text(Assets.label(a))})}}
                OutlinedTextField(url,{url=it},label={Text("URL")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(regex,{regex=it},label={Text("Regex استخراج قیمت")},modifier=Modifier.fillMaxWidth(),minLines=2)
                ToggleLine("فعال",enabled){enabled=it}
                ToggleLine("شرکت در تجمیع",include){include=it}
                ToggleLine("نام کاربری / رمز",useLogin){useLogin=it}
                if(useLogin){
                    OutlinedTextField(username,{username=it},label={Text("نام کاربری")},modifier=Modifier.fillMaxWidth())
                    OutlinedTextField(password,{password=it},label={Text("رمز")},modifier=Modifier.fillMaxWidth(),visualTransformation=PasswordVisualTransformation())
                }
                OutlinedTextField(apiKey,{apiKey=it},label={Text("API Key / Token")},modifier=Modifier.fillMaxWidth(),visualTransformation=PasswordVisualTransformation())
                ToggleLine("OTP / SMS",useOtp){useOtp=it}
                if(useOtp) OutlinedTextField(otp,{otp=it},label={Text("کد OTP")},modifier=Modifier.fillMaxWidth())
                if(result.isNotBlank()) Text(result,color=if(result.startsWith("✓"))Green else Red)
                Button(onClick={
                    scope.launch{
                        result=runCatching{
                            val v=withContext(Dispatchers.IO){GenericSourceFetcher().fetch(current())}
                            "✓ "+NumberFormat.getNumberInstance(Locale.US).format(v)
                        }.getOrElse{"✕ "+(it.message?:"خطا")}
                    }
                },modifier=Modifier.fillMaxWidth()){Text("تست منبع")}
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    TextButton(onClick=onDismiss,modifier=Modifier.weight(1f)){Text("انصراف")}
                    Button(onClick={onSave(current())},modifier=Modifier.weight(1f),enabled=url.isNotBlank()&&regex.isNotBlank()){Text("ذخیره")}
                }
            }
        }
    }
}
