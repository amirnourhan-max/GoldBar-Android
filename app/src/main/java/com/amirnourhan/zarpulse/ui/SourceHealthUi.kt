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

@Composable fun HealthDetails(h:SourceHealth,asset:String="") {
 if(h.checkedAt==0L) { Text("هنوز تست نشده",color=Muted,fontSize=10.sp,lineHeight=14.sp);return }
 Text(if(h.ok) "استخراج موفق: ${priceFmt(h.lastValue,if(asset==Assets.OUNCE) 2 else 0)}" else "خطا: ${h.error}",color=if(h.ok) Green else Red,fontSize=11.sp,lineHeight=15.sp)
 Text("HTTP: ${if(h.httpStatus>0) h.httpStatus else "—"} · ${h.latencyMs} ms · آخرین موفق: ${timeLabel(h.lastSuccessAt)}",color=Muted,fontSize=10.sp,lineHeight=14.sp)
}
