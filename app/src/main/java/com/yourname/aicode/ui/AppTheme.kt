package com.yourname.aicode.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkScheme = darkColorScheme(
    background = Tokens.Bg,
    surface = Tokens.Surface,
    surfaceVariant = Tokens.SurfaceElevated,
    primary = Tokens.Accent,
    onPrimary = Color.Black,
    onBackground = Tokens.TextPrimary,
    onSurface = Tokens.TextPrimary,
    onSurfaceVariant = Tokens.TextMuted,
    outline = Tokens.Border,
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkScheme, content = content)
}
