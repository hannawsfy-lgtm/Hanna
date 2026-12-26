package com.hanna.netguard.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = HannaTeal,
    onPrimary = Color(0xFF00241C),
    primaryContainer = HannaTealContainerDark,
    onPrimaryContainer = HannaTealLight,
    secondary = HannaIndigoLight,
    onSecondary = Color.White,
    secondaryContainer = HannaIndigoContainerDark,
    onSecondaryContainer = Color(0xFFDDE2FF),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkOutline,
    error = StatusBlocked,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = HannaTealDark,
    onPrimary = Color.White,
    primaryContainer = HannaTealContainer,
    onPrimaryContainer = Color(0xFF003B2F),
    secondary = HannaIndigo,
    onSecondary = Color.White,
    secondaryContainer = HannaIndigoContainer,
    onSecondaryContainer = HannaIndigo,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightOutline,
    error = StatusBlocked,
    onError = Color.White
)

@Composable
fun HannaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = HannaTypography,
        content = content
    )
}
