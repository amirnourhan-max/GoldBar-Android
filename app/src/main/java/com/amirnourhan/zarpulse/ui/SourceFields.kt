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

@Composable fun LtrField(value:String,onChange:(String)->Unit,label:String) { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { PremiumOutlinedField(value,onChange,label,Modifier.fillMaxWidth()) } }
@Composable internal fun SecretField(value:String,onChange:(String)->Unit,label:String) { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { OutlinedTextField(value,onChange,label={Text(label,fontSize=12.sp,lineHeight=16.sp)},modifier=Modifier.fillMaxWidth(),visualTransformation=PasswordVisualTransformation(),singleLine=true) } }
