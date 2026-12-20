package com.kvrae.gainy.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF7C8CFF),
    secondary = Color(0xFF4DD0A2),
    tertiary = Color(0xFFFFB74D),
    background = Color(0xFF121212),
    surface = Color(0xFF1B1B1F)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF5B6CFF),
    secondary = Color(0xFF17A589),
    tertiary = Color(0xFFE09100),
    background = Color(0xFFF6F7FB),
    surface = Color(0xFFFFFFFF)
)

@Composable
fun GainyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = (if (dynamicColor) dynamicColorScheme(darkTheme) else null)
        ?: if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

/** Material You colors on Android 12+, `null` where unsupported (older Android, iOS). */
@Composable
internal expect fun dynamicColorScheme(darkTheme: Boolean): ColorScheme?
