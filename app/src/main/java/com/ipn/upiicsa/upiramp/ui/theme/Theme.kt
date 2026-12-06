package com.ipn.upiicsa.upiramp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = IpnGuinda,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9E4),
    onPrimaryContainer = Color(0xFF3E0021),
    secondary = UpiicsaGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFB7F2D7),
    onSecondaryContainer = Color(0xFF002114),
    background = LightBackground,
    surface = LightSurface,
    surfaceVariant = LightSurfaceVariant,
    onBackground = Color(0xFF181C20),
    onSurface = Color(0xFF181C20)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFFB0C9),
    onPrimary = Color(0xFF5D1137),
    primaryContainer = IpnGuinda,
    onPrimaryContainer = Color(0xFFFFD9E4),
    secondary = Color(0xFF83D6B4),
    onSecondary = Color(0xFF003824),
    secondaryContainer = UpiicsaGreen,
    onSecondaryContainer = Color(0xFFB7F2D7),
    background = DarkBackground,
    surface = DarkSurface,
    surfaceVariant = DarkSurfaceVariant,
    onBackground = Color(0xFFE2E5E9),
    onSurface = Color(0xFFE2E5E9)
)

private val HighContrastColorScheme = darkColorScheme(
    primary = Color(0xFFFFEB3B),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF332D00),
    onPrimaryContainer = Color(0xFFFFEB3B),
    secondary = Color(0xFF00E5FF),
    onSecondary = Color.Black,
    background = Color.Black,
    surface = Color(0xFF0D0D0D),
    surfaceVariant = Color(0xFF1F1F1F),
    onBackground = Color.White,
    onSurface = Color.White
)

@Composable
fun UPIRAMPTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    highContrast: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        highContrast -> HighContrastColorScheme
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}