package com.amirnourhan.zarpulse.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Gold = Color(0xFFE3BB57)
val GoldSoft = Color(0xFFB98A31)
val Bg = Color(0xFF070A0E)
val SurfaceDeep = Color(0xFF10151B)
val SurfaceAlt = Color(0xFF151B22)
val Green = Color(0xFF35D98A)
val Red = Color(0xFFFF6B73)
val Muted = Color(0xFF8C95A3)
val TextMain = Color(0xFFF6F2E8)

@Composable
fun ScreenHeader(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("⋮    ◌    ⌕", color = TextMain, fontSize = 22.sp)
            Text("ZAR PULSE ▥", color = Gold, fontWeight = FontWeight.Black, fontSize = 24.sp)
        }
        Text(title, color = TextMain, fontWeight = FontWeight.Black, fontSize = 26.sp)
        Text(subtitle, color = Muted, fontSize = 13.sp)
    }
}

@Composable
fun GoldCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = SurfaceDeep,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, GoldSoft.copy(alpha = .75f))
    ) {
        Column(
            Modifier.background(Brush.verticalGradient(listOf(Color(0xFF17130D), SurfaceDeep))).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) { content() }
    }
}

@Composable
fun DarkCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = SurfaceAlt,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Color(0xFF2C3540))
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) { content() }
    }
}

@Composable
fun SectionTitle(title: String, icon: String = "◆") {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(icon, color = Gold, fontSize = 19.sp)
        Text(title, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }
}
