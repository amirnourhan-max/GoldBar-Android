package com.amirnourhan.zarpulse.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ZarColors = darkColorScheme(
    primary = Color(0xFFE3BB57),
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
    MaterialTheme(colorScheme = ZarColors, content = content)
}
