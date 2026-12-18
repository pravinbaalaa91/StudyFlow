package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

@Composable
fun StudyTimerTheme(
    palette: StudyPalette = StudyThemes.MidnightBlue,
    content: @Composable () -> Unit
) {
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.accent2,
            onSecondary = palette.onAccent,
            background = palette.bg,
            onBackground = palette.textPrimary,
            surface = palette.card,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.cardHover,
            onSurfaceVariant = palette.textMuted,
            outline = palette.border,
            error = palette.rose
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.accent2,
            onSecondary = palette.onAccent,
            background = palette.bg,
            onBackground = palette.textPrimary,
            surface = palette.card,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.cardHover,
            onSurfaceVariant = palette.textMuted,
            outline = palette.border,
            error = palette.rose
        )
    }

    CompositionLocalProvider(LocalStudyPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
