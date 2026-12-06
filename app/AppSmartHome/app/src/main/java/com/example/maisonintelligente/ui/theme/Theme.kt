package com.example.maisonintelligente.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SchemaClair = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5F1F3),
    onPrimaryContainer = Navy,
    secondary = Navy,
    tertiary = Amber,
    background = Fond,
    onBackground = TextDark,
    surface = Color.White,
    onSurface = TextDark,
    surfaceVariant = Color(0xFFE6EEF3),
    onSurfaceVariant = TextMuted,
    error = Coral
)

@Composable
fun MaisonIntelligenteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SchemaClair,
        typography = Typography,
        content = content
    )
}
