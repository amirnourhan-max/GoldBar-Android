package com.amirnourhan.zarpulse.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.amirnourhan.zarpulse.R
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp

private val ZarColors = darkColorScheme(
    primary = Color(0xFFE3BB57),
    secondary = Color(0xFFE3BB57),
    secondaryContainer = Color(0xFF4B3B20),
    onSecondaryContainer = Color(0xFFFFE6A3),
    onPrimary = Color(0xFF171209),
    background = Color(0xFF070A0E),
    onBackground = Color(0xFFF6F2E8),
    surface = Color(0xFF10151B),
    onSurface = Color(0xFFF6F2E8),
    surfaceVariant = Color(0xFF171D24),
    onSurfaceVariant = Color(0xFF929BA8),
    error = Color(0xFFFF6B73)
)

@Composable
fun ZarPulseTheme(content: @Composable () -> Unit) {
    val font=FontFamily(Font(R.font.vazirmatn));val t=Typography()
    MaterialTheme(colorScheme=ZarColors,typography=Typography(
        displayLarge=t.displayLarge.copy(fontFamily=font),displayMedium=t.displayMedium.copy(fontFamily=font),displaySmall=t.displaySmall.copy(fontFamily=font),
        headlineLarge=t.headlineLarge.copy(fontFamily=font),headlineMedium=t.headlineMedium.copy(fontFamily=font),headlineSmall=t.headlineSmall.copy(fontFamily=font),
        titleLarge=t.titleLarge.copy(fontFamily=font),titleMedium=t.titleMedium.copy(fontFamily=font),titleSmall=t.titleSmall.copy(fontFamily=font),
        bodyLarge=t.bodyLarge.copy(fontFamily=font),bodyMedium=t.bodyMedium.copy(fontFamily=font),bodySmall=t.bodySmall.copy(fontFamily=font),
        labelLarge=t.labelLarge.copy(fontFamily=font),labelMedium=t.labelMedium.copy(fontFamily=font),labelSmall=t.labelSmall.copy(fontFamily=font)),content=content)
}
