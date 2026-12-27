package com.luoge.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LuogeColors = darkColorScheme(
    primary = TextPrimary,
    onPrimary = Background,
    secondary = QuadrantImportantNotUrgent,
    onSecondary = Background,
    background = Background,
    onBackground = TextPrimary,
    surface = Surface,
    onSurface = TextPrimary,
    surfaceVariant = Surface2,
    onSurfaceVariant = TextSecondary,
    outline = BorderStrong,
    error = Danger,
    onError = Background,
)

@Composable
fun LuogeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LuogeColors,
        typography = LuogeTypography,
        content = content,
    )
}
