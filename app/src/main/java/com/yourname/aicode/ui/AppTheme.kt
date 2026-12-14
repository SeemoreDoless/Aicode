package com.yourname.aicode.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkScheme = darkColorScheme(
    background = Color(0xFF000000),
    surface = Color(0xFF111419),
    surfaceVariant = Color(0xFF171B22),
    primary = Color(0xFF7C8CFF),
    onPrimary = Color(0xFF000000),
    onBackground = Color(0xFFE6EAF0),
    onSurface = Color(0xFFE6EAF0),
    onSurfaceVariant = Color(0xFF8A94A6),
    outline = Color(0xFF232A33),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkScheme, content = content)
}
