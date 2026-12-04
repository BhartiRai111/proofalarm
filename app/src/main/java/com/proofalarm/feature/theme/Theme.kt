package com.proofalarm.feature.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val NightColors = darkColorScheme(
    primary = NeonGreen,
    onPrimary = Color(0xFF102014),
    secondary = SoftGreen,
    background = NightBackground,
    surface = NightSurface,
    surfaceVariant = NightSurfaceVariant,
    onBackground = NightText,
    onSurface = NightText,
    onSurfaceVariant = NightMuted
)

private val DayColors = lightColorScheme(
    primary = Color(0xFF267A42),
    onPrimary = Color.White,
    secondary = Color(0xFF4C8B5D),
    background = Color(0xFFF4F7F3),
    surface = Color.White,
    surfaceVariant = Color(0xFFE8EEE7),
    onBackground = Color(0xFF172019),
    onSurface = Color(0xFF172019),
    onSurfaceVariant = Color(0xFF68736B)
)

@Composable
fun ProofAlarmTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) NightColors else DayColors, typography = ProofAlarmTypography, content = content)
}
