package com.marqtechnologies.cm41m

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Marq brand: dark green + bronze on brushed-metal light grey. */
object Brand {
    val Green = Color(0xFF1F4A3D)
    val Bronze = Color(0xFF9C6B43)
    val Grey = Color(0xFFECEEED)
    val Chip = Color(0xFFE1E5E3)
    val Ink = Color(0xFF1B1F1D)
    val Muted = Color(0xFF5E6762)
    val Danger = Color(0xFFB3392F)
    val DangerSoft = Color(0xFFF7E4E1)
    val Amber = Color(0xFFB7791F)
}

@Composable
fun Cm41mTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Brand.Green,
            onPrimary = Color.White,
            secondary = Brand.Bronze,
            onSecondary = Color.White,
            background = Brand.Grey,
            onBackground = Brand.Ink,
            surface = Color.White,
            onSurface = Brand.Ink,
            surfaceVariant = Brand.Chip,
            onSurfaceVariant = Brand.Muted,
            error = Brand.Danger,
        ),
        content = content,
    )
}
