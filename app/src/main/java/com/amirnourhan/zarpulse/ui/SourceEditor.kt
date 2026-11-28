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

@Composable internal fun SourceEditor(source:SourceConfig,onDismiss:()->Unit,onSave:(SourceConfig)->Unit) {
 var draft by remember(source.id) { mutableStateOf(source) };var weight by remember { mutableStateOf(source.weight.toString()) };var priority by remember { mutableStateOf(source.priority.toString()) };var multiplier by remember { mutableStateOf(source.multiplier.toString()) }
 var health by remember { mutableStateOf<SourceHealth?>(null) };var testing by remember { mutableStateOf(false) };var error by remember { mutableStateOf("") };val scope=rememberCoroutineScope();val context=LocalContext.current
 fun current()=draft.copy(weight=PriceExtraction.normalize(weight).toDoubleOrNull() ?: 0.0,priority=PriceExtraction.normalize(priority).toIntOrNull() ?: 0,multiplier=PriceExtraction.normalize(multiplier).toDoubleOrNull() ?: 0.0)
 Dialog(onDismissRequest=onDismiss) { Surface(shape=androidx.compose.foundation.shape.RoundedCornerShape(24.dp),color=SurfaceDeep) { Column(Modifier.fillMaxWidth().heightIn(max=700.dp).padding(16.dp).verticalScroll(rememberScrollState()).imePadding(),verticalArrangement=Arrangement.spacedBy(9.dp)) {
  SectionTitle("تنظیم منبع",Icons.Rounded.Link);PremiumOutlinedField(draft.name,{draft=draft.copy(name=it)},"Name · نام",Modifier.fillMaxWidth())
  LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) { items(Assets.all) { a->FilterChip(draft.asset==a,{draft=draft.copy(asset=a)},label={Text(Assets.label(a))}) } }
  LtrField(draft.url,{draft=draft.copy(url=it)},"URL · HTTPS");ToggleLine("فعال",draft.enabled){draft=draft.copy(enabled=it)};ToggleLine("Include in aggregation",draft.includeInAverage){draft=draft.copy(includeInAverage=it)}
  LtrField(priority,{priority=it},"Priority · عدد کمتر = اولویت بیشتر");LtrField(weight,{weight=it},"Weight · وزن منبع")
  LtrField(draft.jsonPath,{draft=draft.copy(jsonPath=it)},"JSONPath · $.data.price");LtrField(draft.cssSelector,{draft=draft.copy(cssSelector=it)},"CSS Selector · .price");LtrField(draft.regex,{draft=draft.copy(regex=it)},"Regex · گروه اول قیمت است")
  Text("JSONPath یا CSS ابتدا اجرا می‌شود؛ Regex اختیاری روی نتیجه اعمال می‌شود.",fontSize=10.sp,lineHeight=14.sp,color=Muted)
  LtrField(multiplier,{multiplier=it},"Multiplier · ضریب")
  LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) { items(listOf("NONE" to "واحد پایه","RIAL_TO_TOMAN" to "ریال → تومان","MITHQAL740_TO_GRAM750" to "مثقال ۷۴۰ → گرم ۷۵۰")) { (v,l)->FilterChip(draft.unitConversion==v,{draft=draft.copy(unitConversion=v)},label={Text(l,fontSize=11.sp,lineHeight=15.sp)}) } }
  Text("واحد پایه تومان است؛ اونس به دلار با دو رقم اعشار. قیمت آبشده به مثقال است.",color=Muted,fontSize=10.sp,lineHeight=14.sp)
  SecretField(draft.apiKey,{draft=draft.copy(apiKey=it)},"API Key");LtrField(draft.apiHeader,{draft=draft.copy(apiHeader=it)},"API Key Header");SecretField(draft.token,{draft=draft.copy(token=it)},"Bearer Token")
  ToggleLine("Username / Password",draft.useLogin){draft=draft.copy(useLogin=it)}
  if(draft.useLogin) { LtrField(draft.username,{draft=draft.copy(username=it)},"Username");SecretField(draft.password,{draft=draft.copy(password=it)},"Password") }
  ToggleLine("OTP Header",draft.useSmsOtp){draft=draft.copy(useSmsOtp=it)}
  if(draft.useSmsOtp) { SecretField(draft.otpCode,{draft=draft.copy(otpCode=it)},"OTP");LtrField(draft.otpHeader,{draft=draft.copy(otpHeader=it)},"OTP Header") }
  Text("OTP فقط کد واردشده را در درخواست می‌فرستد؛ ورود تعاملی یا دریافت پیامک خودکار نیست.",color=Muted,fontSize=10.sp,lineHeight=14.sp)
  OutlinedTextField(draft.customHeaders,{draft=draft.copy(customHeaders=it)},label={Text("Custom Headers · Name: Value")},minLines=2,modifier=Modifier.fillMaxWidth())
  health?.let { HealthDetails(it,draft.asset) }
  OutlinedButton({testing=true;scope.launch { try { health=SourceTester(context).test(current()) } finally { testing=false } }},enabled=!testing,modifier=Modifier.fillMaxWidth()) { Text(if(testing) "در حال تست…" else "Test Source") }
  if(error.isNotBlank()) Text(error,color=Red,fontSize=11.sp,lineHeight=15.sp)
  GoldButton("ذخیره منبع",{val s=current();if(s.name.isBlank()||!s.url.startsWith("https://")||s.weight<=0||!s.weight.isFinite()||s.multiplier<=0||!s.multiplier.isFinite()||s.priority<1||(s.regex.isBlank()&&s.jsonPath.isBlank()&&s.cssSelector.isBlank())) error="نام، HTTPS، روش استخراج و ضرایب مثبت لازم است." else onSave(s)})
  TextButton(onDismiss,Modifier.fillMaxWidth()) { Text("انصراف") }
 } } }
}
