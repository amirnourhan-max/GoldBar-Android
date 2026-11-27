package com.amirnourhan.zarpulse.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Gold = Color(0xFFE1B956)
val Gold2 = Color(0xFFF0D38A)
val GoldSoft = Color(0xFF8D6927)
val Bg = Color(0xFF06080B)
val Bg2 = Color(0xFF0A0E13)
val SurfaceDeep = Color(0xFF0E1319)
val SurfaceAlt = Color(0xFF131A22)
val SurfaceLift = Color(0xFF18212B)
val Stroke = Color(0xFF26313D)
val Green = Color(0xFF37DB8F)
val Red = Color(0xFFFF6F78)
val Cyan = Color(0xFF4FD7EA)
val Muted = Color(0xFF8C96A4)
val TextMain = Color(0xFFF8F5ED)

@Composable
fun ScreenHeader(title: String, subtitle: String, live: Boolean = false) {
    Column(
        Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                Text("ZAR PULSE", color = Gold, fontWeight = FontWeight.Black, fontSize = 25.sp, letterSpacing = 1.sp)
                Text("MARKET TERMINAL", color = Muted, fontSize = 9.sp, letterSpacing = 1.8.sp)
            }
            if (live) {
                Surface(
                    color = Green.copy(alpha = .12f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, Green.copy(alpha = .35f))
                ) {
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(Green))
                        Text("LIVE", color = Green, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Text(title, color = TextMain, fontWeight = FontWeight.Black, fontSize = 28.sp)
        Text(subtitle, color = Muted, fontSize = 13.sp)
    }
}

@Composable
fun PremiumCard(
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val border = if (accent) Gold.copy(alpha = .55f) else Stroke
    val brush = if (accent) {
        Brush.linearGradient(listOf(Color(0xFF18140B), Color(0xFF11161D), Color(0xFF0D1218)))
    } else {
        Brush.verticalGradient(listOf(SurfaceLift.copy(alpha=.72f), SurfaceDeep))
    }
    Surface(
        modifier = modifier,
        color = Color.Transparent,
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, border)
    ) {
        Column(
            Modifier.background(brush).padding(17.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
fun GoldCard(content: @Composable ColumnScope.() -> Unit) = PremiumCard(accent = true, content = content)

@Composable
fun DarkCard(content: @Composable ColumnScope.() -> Unit) = PremiumCard(accent = false, content = content)

@Composable
fun SectionTitle(title: String, icon: ImageVector = Icons.Rounded.AutoAwesome) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            icon, contentDescription = null, tint = Gold,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(title, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 17.sp)
    }
}

@Composable
fun InfoPill(text: String, color: Color = Gold, icon: ImageVector? = null) {
    Surface(
        color = color.copy(alpha = .10f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, color.copy(alpha=.28f))
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) Icon(icon, null, tint = color, modifier = Modifier.size(13.dp))
            Text(text, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun IconBubble(icon: ImageVector, tint: Color = Gold) {
    Box(
        Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(tint.copy(alpha=.10f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun ZarBottomNav(selected: Int, onSelect: (Int) -> Unit) {
    val items = listOf(
        Triple("بازار", Icons.Rounded.Dashboard, 0),
        Triple("نمودار", Icons.Rounded.ShowChart, 1),
        Triple("هشدارها", Icons.Rounded.NotificationsNone, 2),
        Triple("محاسبه", Icons.Rounded.Calculate, 3),
        Triple("تنظیمات", Icons.Rounded.Tune, 4)
    )
    Surface(
        color = Color(0xFF0A0E13),
        shadowElevation = 18.dp,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, Stroke.copy(alpha=.8f))
    ) {
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            items.forEach { (label, icon, index) ->
                val active = selected == index
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (active) Gold.copy(alpha=.11f) else Color.Transparent)
                        .clickable { onSelect(index) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(icon, null, tint = if (active) Gold else Muted, modifier = Modifier.size(21.dp))
                    Text(label, color = if (active) Gold else Muted, fontSize = 10.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
fun PremiumOutlinedField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = { Text(label) },
        singleLine = singleLine,
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Gold,
            unfocusedBorderColor = Stroke,
            focusedLabelColor = Gold,
            unfocusedLabelColor = Muted,
            focusedTextColor = TextMain,
            unfocusedTextColor = TextMain,
            cursorColor = Gold,
            focusedContainerColor = SurfaceDeep.copy(alpha=.45f),
            unfocusedContainerColor = SurfaceDeep.copy(alpha=.35f)
        )
    )
}


@Composable
fun SectionTitle(title: String, iconText: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(28.dp).clip(RoundedCornerShape(10.dp)).background(Gold.copy(alpha=.10f)),
            contentAlignment = Alignment.Center
        ) {
            Text(iconText, color = Gold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
        Spacer(Modifier.width(8.dp))
        Text(title, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 17.sp)
    }
}
