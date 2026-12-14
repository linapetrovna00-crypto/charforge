package com.vibe.charforge.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Purple = Color(0xFF6750A4)
private val PurpleDark = Color(0xFFD0BCFF)
private val BackgroundLight = Color(0xFFFEF7FF)
private val BackgroundDark = Color(0xFF141218)

private val LightColors = lightColorScheme(
    primary = Purple,
    background = BackgroundLight
)

private val DarkColors = darkColorScheme(
    primary = PurpleDark,
    background = BackgroundDark
)

@Composable
fun CharForgeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}
