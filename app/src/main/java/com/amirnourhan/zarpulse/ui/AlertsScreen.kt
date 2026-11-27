package com.amirnourhan.zarpulse.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.amirnourhan.zarpulse.data.AlertStore
import com.amirnourhan.zarpulse.data.Assets
import com.amirnourhan.zarpulse.data.MarketSnapshot
import java.text.NumberFormat
import java.util.Locale

@Composable
fun AlertsScreen(snapshot: MarketSnapshot, padding: PaddingValues) {
    val context = LocalContext.current
    val store = remember { AlertStore(context) }
    var rules by remember { mutableStateOf(store.load()) }
    var showAdd by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Spacer(Modifier.height(12.dp))
            Text("هشدار قیمت", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("وقتی قیمت از حد تعیین‌شده عبور کند اعلان دریافت می‌کنی.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(rules) { rule ->
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(Assets.label(rule.asset), fontWeight = FontWeight.Bold)
                        Text(
                            (if (rule.above) "بالاتر از " else "پایین‌تر از ") +
                                NumberFormat.getNumberInstance(Locale.US).format(rule.target),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = rule.enabled,
                        onCheckedChange = { enabled ->
                            val updated = rule.copy(enabled = enabled)
                            store.update(updated)
                            rules = store.load()
                        }
                    )
                    TextButton(onClick = { store.delete(rule.id); rules = store.load() }) { Text("حذف") }
                }
            }
        }
        item {
            Button(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) { Text("＋ هشدار جدید") }
        }
    }

    if (showAdd) {
        AddAlertDialog(
            onDismiss = { showAdd = false },
            onSave = { asset, above, target ->
                store.add(asset, above, target)
                rules = store.load()
                showAdd = false
            }
        )
    }
}

@Composable
private fun AddAlertDialog(onDismiss: () -> Unit, onSave: (String, Boolean, Long) -> Unit) {
    var asset by remember { mutableStateOf(Assets.GOLD18) }
    var above by remember { mutableStateOf(true) }
    var target by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("هشدار جدید") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(Assets.GOLD18, Assets.ABSHODEH, Assets.USD, Assets.COIN_CASH, Assets.USDT)) { key ->
                        FilterChip(selected = asset == key, onClick = { asset = key }, label = { Text(Assets.label(key)) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = above, onClick = { above = true }, label = { Text("بالاتر از") })
                    FilterChip(selected = !above, onClick = { above = false }, label = { Text("پایین‌تر از") })
                }
                OutlinedTextField(value = target, onValueChange = { target = it.filter(Char::isDigit) }, label = { Text("قیمت هدف") })
            }
        },
        confirmButton = {
            TextButton(onClick = { target.toLongOrNull()?.let { onSave(asset, above, it) } }) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
