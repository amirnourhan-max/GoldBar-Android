package com.amirnourhan.zarpulse.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.amirnourhan.zarpulse.data.Assets
import com.amirnourhan.zarpulse.data.GenericSourceFetcher
import com.amirnourhan.zarpulse.data.MarketStore
import com.amirnourhan.zarpulse.data.MarketWorker
import com.amirnourhan.zarpulse.data.SourceConfig
import com.amirnourhan.zarpulse.data.SourceStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(onChanged: () -> Unit, padding: PaddingValues) {
    val context = LocalContext.current
    val sourceStore = remember { SourceStore(context) }
    val marketStore = remember { MarketStore(context) }

    var sources by remember { mutableStateOf(sourceStore.loadSources()) }
    var editing by remember { mutableStateOf<SourceConfig?>(null) }
    var method by remember { mutableStateOf(sourceStore.aggregationMethod) }
    var outlier by remember { mutableStateOf(sourceStore.outlierPercent.toString()) }
    var refresh by remember { mutableStateOf(sourceStore.refreshMinutes) }
    var talaKey by remember { mutableStateOf(marketStore.talaApiKey) }
    var widgetAssets by remember { mutableStateOf(sourceStore.widgetAssets) }
    var justEnabled by remember { mutableStateOf(sourceStore.justEnabled) }
    var justUrl by remember { mutableStateOf(sourceStore.justUrl) }
    var talaEnabled by remember { mutableStateOf(sourceStore.talaEnabled) }
    var talaUrl by remember { mutableStateOf(sourceStore.talaUrl) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Spacer(Modifier.height(12.dp))
            Text("تنظیمات", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        item {
            SettingsCard("تجمیع قیمت") {
                Text("روش محاسبه قیمت نهایی", color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("SMART", "MEAN", "MEDIAN", "WEIGHTED")) { item ->
                        FilterChip(
                            selected = method == item,
                            onClick = {
                                method = item
                                sourceStore.aggregationMethod = item
                                onChanged()
                            },
                            label = {
                                Text(
                                    when (item) {
                                        "MEAN" -> "میانگین"
                                        "MEDIAN" -> "میانه"
                                        "WEIGHTED" -> "وزنی"
                                        else -> "هوشمند"
                                    }
                                )
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = outlier,
                    onValueChange = { outlier = it },
                    label = { Text("حد حذف داده پرت (%)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        outlier.toDoubleOrNull()?.let { sourceStore.outlierPercent = it }
                        onChanged()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("ذخیره تنظیمات تجمیع") }
            }
        }

        item {
            SettingsCard("بروزرسانی") {
                Text("فاصله بروزرسانی پس‌زمینه؛ حداقل اندروید ۱۵ دقیقه است.")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15L, 30L, 60L).forEach { m ->
                        FilterChip(
                            selected = refresh == m,
                            onClick = {
                                refresh = m
                                sourceStore.refreshMinutes = m
                                MarketWorker.schedule(context)
                            },
                            label = { Text(m.toString() + " دقیقه") }
                        )
                    }
                }
            }
        }

        item {
            SettingsCard("Tala.ir") {
                OutlinedTextField(
                    value = talaKey,
                    onValueChange = { talaKey = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("x-api-key") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                Button(
                    onClick = {
                        marketStore.talaApiKey = talaKey
                        MarketWorker.refreshNow(context)
                        onChanged()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("ذخیره کلید و تست در بروزرسانی بعدی") }
            }
        }

        item {
            SettingsCard("ویجت") {
                Text("حداکثر ۴ نرخ برای ویجت انتخاب کن.")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(Assets.all) { asset ->
                        val selected = asset in widgetAssets
                        FilterChip(
                            selected = selected,
                            onClick = {
                                widgetAssets = if (selected) {
                                    widgetAssets.filterNot { it == asset }.ifEmpty { widgetAssets }
                                } else if (widgetAssets.size < 4) {
                                    widgetAssets + asset
                                } else widgetAssets
                                sourceStore.widgetAssets = widgetAssets
                            },
                            label = { Text(Assets.label(asset)) }
                        )
                    }
                }
            }
        }

        item {
            SettingsCard("منابع قیمت") {
                Text(
                    "می‌توانی چندین URL برای یک دارایی تعریف کنی و مشخص کنی در قیمت نهایی شرکت کند یا فقط برای مقایسه باشد.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = { editing = SourceStore.newSource() }, modifier = Modifier.fillMaxWidth()) {
                    Text("＋ افزودن منبع")
                }
            }
        }

        items(sources, key = { it.id }) { source ->
            val health = sourceStore.health(source.id)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(source.name, fontWeight = FontWeight.Bold)
                            Text(Assets.label(source.asset) + " • " + if (source.includeInAverage) "در میانگین" else "فقط مانیتور", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(if (health.ok) "● OK" else "● OFF", color = if (health.ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                    }
                    if (health.checkedAt > 0) {
                        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(health.checkedAt))
                        val value = health.lastValue?.let { NumberFormat.getNumberInstance(Locale.US).format(it) } ?: "—"
                        Text("آخرین تست: " + value + " • " + health.latencyMs + " ms • " + time, style = MaterialTheme.typography.bodySmall)
                    }
                    if (health.error.isNotBlank()) {
                        Text(health.error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { editing = source }) { Text("ویرایش") }
                        TextButton(onClick = {
                            sourceStore.delete(source.id)
                            sources = sourceStore.loadSources()
                            onChanged()
                        }) { Text("حذف") }
                    }
                }
            }
        }

        item {
            Text(
                "Basic Auth، API Key و OTP Header برای منابعی که این روش‌ها را پشتیبانی می‌کنند قابل تنظیم‌اند. لاگین فرم و دریافت خودکار SMS برای هر سایت نیاز به Adapter همان سایت دارد.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(18.dp))
        }
    }

    editing?.let { source ->
        SourceEditorDialog(
            source = source,
            onDismiss = { editing = null },
            onSave = { saved ->
                sourceStore.upsert(saved)
                sources = sourceStore.loadSources()
                editing = null
                MarketWorker.refreshNow(context)
                onChanged()
            }
        )
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun SourceEditorDialog(
    source: SourceConfig,
    onDismiss: () -> Unit,
    onSave: (SourceConfig) -> Unit
) {
    var name by remember(source.id) { mutableStateOf(source.name) }
    var asset by remember(source.id) { mutableStateOf(source.asset) }
    var url by remember(source.id) { mutableStateOf(source.url) }
    var regex by remember(source.id) { mutableStateOf(source.regex) }
    var enabled by remember(source.id) { mutableStateOf(source.enabled) }
    var include by remember(source.id) { mutableStateOf(source.includeInAverage) }
    var weight by remember(source.id) { mutableStateOf(source.weight.toString()) }
    var multiplier by remember(source.id) { mutableStateOf(source.multiplier.toString()) }
    var useLogin by remember(source.id) { mutableStateOf(source.useLogin) }
    var username by remember(source.id) { mutableStateOf(source.username) }
    var password by remember(source.id) { mutableStateOf(source.password) }
    var apiKey by remember(source.id) { mutableStateOf(source.apiKey) }
    var apiHeader by remember(source.id) { mutableStateOf(source.apiHeader) }
    var useOtp by remember(source.id) { mutableStateOf(source.useSmsOtp) }
    var otpCode by remember(source.id) { mutableStateOf(source.otpCode) }
    var otpHeader by remember(source.id) { mutableStateOf(source.otpHeader) }
    var testResult by remember(source.id) { mutableStateOf("") }
    var testing by remember(source.id) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun current() = source.copy(
        name = name.trim().ifBlank { "منبع" },
        asset = asset,
        url = url.trim(),
        regex = regex,
        enabled = enabled,
        includeInAverage = include,
        weight = weight.toDoubleOrNull() ?: 1.0,
        multiplier = multiplier.toDoubleOrNull() ?: 1.0,
        useLogin = useLogin,
        username = username,
        password = password,
        apiKey = apiKey,
        apiHeader = apiHeader.ifBlank { "x-api-key" },
        useSmsOtp = useOtp,
        otpCode = otpCode,
        otpHeader = otpHeader.ifBlank { "X-OTP-Code" }
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
                Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text("ویرایش منبع", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(name, { name = it }, label = { Text("نام منبع") }, modifier = Modifier.fillMaxWidth())
                Text("دارایی")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(Assets.all) { key ->
                        FilterChip(selected = asset == key, onClick = { asset = key }, label = { Text(Assets.label(key)) })
                    }
                }
                OutlinedTextField(url, { url = it }, label = { Text("URL دریافت قیمت") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    regex,
                    { regex = it },
                    label = { Text("Regex؛ گروه اول باید قیمت باشد") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                OutlinedTextField(weight, { weight = it }, label = { Text("وزن منبع") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(multiplier, { multiplier = it }, label = { Text("ضریب تبدیل؛ پیش‌فرض 1") }, modifier = Modifier.fillMaxWidth())

                ToggleRow("فعال", enabled) { enabled = it }
                ToggleRow("شرکت در قیمت تجمیعی", include) { include = it }
                HorizontalDivider()

                ToggleRow("نام کاربری / رمز عبور (Basic Auth)", useLogin) { useLogin = it }
                if (useLogin) {
                    OutlinedTextField(username, { username = it }, label = { Text("نام کاربری") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        password,
                        { password = it },
                        label = { Text("رمز عبور") },
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = PasswordVisualTransformation()
                    )
                }

                OutlinedTextField(apiHeader, { apiHeader = it }, label = { Text("نام Header کلید API") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    apiKey,
                    { apiKey = it },
                    label = { Text("API Key / Token") },
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation()
                )

                ToggleRow("ورود OTP / SMS", useOtp) { useOtp = it }
                if (useOtp) {
                    OutlinedTextField(otpHeader, { otpHeader = it }, label = { Text("OTP Header") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(otpCode, { otpCode = it }, label = { Text("کد OTP فعلی") }, modifier = Modifier.fillMaxWidth())
                }

                if (testResult.isNotBlank()) {
                    Text(testResult, color = if (testResult.startsWith("✓")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                }

                Button(
                    onClick = {
                        testing = true
                        scope.launch {
                            testResult = runCatching {
                                val value = withContext(Dispatchers.IO) { GenericSourceFetcher().fetch(current()) }
                                "✓ قیمت استخراج شد: " + NumberFormat.getNumberInstance(Locale.US).format(value)
                            }.getOrElse { "✕ " + (it.message ?: "خطا") }
                            testing = false
                        }
                    },
                    enabled = !testing,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (testing) "در حال تست..." else "تست منبع") }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("انصراف") }
                    Button(
                        onClick = { onSave(current()) },
                        enabled = url.isNotBlank() && regex.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) { Text("ذخیره") }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
