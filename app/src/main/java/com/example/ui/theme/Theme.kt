package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val GeminiColorScheme = darkColorScheme(
    primary = GeminiBlue,
    secondary = GeminiPurple,
    tertiary = GeminiPink,
    background = GeminiDarkBackground,
    surface = GeminiSurface,
    onBackground = GeminiTextWhite,
    onSurface = GeminiTextWhite,
    surfaceVariant = GeminiUserBubble,
    onSurfaceVariant = GeminiTextWhite
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Default to Gemini dark theme
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GeminiColorScheme,
        typography = Typography,
        content = content
    )
}
