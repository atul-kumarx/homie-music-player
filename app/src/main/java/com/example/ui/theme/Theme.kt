package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

val LocalHomiePalette = staticCompositionLocalOf {
    HomieAppTheme.MIDNIGHT_PURPLE.toPalette()
}

@Composable
fun HomieTheme(
    appTheme: HomieAppTheme = HomieAppTheme.MIDNIGHT_PURPLE,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val palette = appTheme.toPalette()

    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.primaryAccent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.surfaceContainer,
            onPrimaryContainer = palette.primaryAccent,
            secondary = palette.secondaryAccent,
            onSecondary = palette.onAccent,
            secondaryContainer = palette.surfaceContainer,
            onSecondaryContainer = palette.secondaryAccent,
            tertiary = palette.highlightAccent,
            onTertiary = palette.onAccent,
            background = palette.backgroundBottom,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.cardBgStart,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.cardBorder
        )
    } else {
        lightColorScheme(
            primary = palette.primaryAccent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.surfaceContainer,
            onPrimaryContainer = palette.primaryAccent,
            secondary = palette.secondaryAccent,
            onSecondary = palette.onAccent,
            secondaryContainer = palette.surfaceContainer,
            onSecondaryContainer = palette.secondaryAccent,
            tertiary = palette.highlightAccent,
            onTertiary = palette.onAccent,
            background = palette.backgroundBottom,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.cardBgStart,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.cardBorder
        )
    }

    CompositionLocalProvider(LocalHomiePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
