package com.imryuma.picocontrolcenter.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Accent = Color(0xFF5EE6D0)
val Hot = Color(0xFFFF6B6B)
val Warm = Color(0xFFFFB454)
val Cool = Color(0xFF6FA8FF)

private val scheme = darkColorScheme(
    primary = Accent,
    onPrimary = Color(0xFF00201B),
    primaryContainer = Color(0xFF12453E),
    onPrimaryContainer = Color(0xFFB8FFF1),
    secondary = Color(0xFF9DB4FF),
    secondaryContainer = Color(0xFF26335A),
    onSecondaryContainer = Color(0xFFDCE3FF),
    tertiary = Warm,
    background = Color(0xFF0B0F17),
    onBackground = Color(0xFFE3E7EF),
    surface = Color(0xFF0B0F17),
    onSurface = Color(0xFFE3E7EF),
    surfaceVariant = Color(0xFF1A2130),
    onSurfaceVariant = Color(0xFFA9B3C6),
    surfaceContainer = Color(0xFF131926),
    surfaceContainerHigh = Color(0xFF1A2130),
    surfaceContainerHighest = Color(0xFF222A3B),
    outline = Color(0xFF3A4458),
    outlineVariant = Color(0xFF283044),
    error = Hot,
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}

fun tempColor(t: Float?): Color = when {
    t == null -> Color.Unspecified
    t >= 75 -> Hot
    t >= 62 -> Warm
    else -> Accent
}
