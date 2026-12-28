package com.example.mobile_supermarket.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MarketColors = lightColorScheme(
    primary = Color(0xFFA53B12), onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDFCA), onPrimaryContainer = Color(0xFF401300),
    secondary = Color(0xFF53643F), secondaryContainer = Color(0xFFE2EBCD),
    onSecondaryContainer = Color(0xFF293719),
    background = Color(0xFFFFF8EF), onBackground = Color(0xFF27201B),
    surface = Color(0xFFFFFDFA), onSurface = Color(0xFF27201B),
    surfaceVariant = Color(0xFFF5E8DF), onSurfaceVariant = Color(0xFF66544A),
    outline = Color(0xFF8D766A), outlineVariant = Color(0xFFE9D9CE),
    surfaceContainer = Color(0xFFF9EEE6), surfaceContainerHighest = Color(0xFFF4E6DB)
)

// The first design review uses a fixed light palette.
@Composable
fun Mobile_supermarketTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = MarketColors, typography = Typography, content = content)
}
