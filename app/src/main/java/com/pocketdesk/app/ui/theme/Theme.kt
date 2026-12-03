package com.pocketdesk.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E2FF),
    onPrimaryContainer = Color(0xFF16135C),
    secondary = Color(0xFF5B6478),
    onSecondary = Color.White,
    tertiaryContainer = Color(0xFFFFE9C7),
    onTertiaryContainer = Color(0xFF5A3A00),
    background = Color(0xFFF3F4FA),
    onBackground = Color(0xFF171923),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF171923),
    surfaceVariant = Color(0xFFECEEF6),
    onSurfaceVariant = Color(0xFF5A5F73),
    outlineVariant = Color(0xFFD5D9E8)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA5A8FF),
    onPrimary = Color(0xFF1B1A6B),
    primaryContainer = Color(0xFF2E2D8F),
    onPrimaryContainer = Color(0xFFE3E2FF),
    secondary = Color(0xFFB4BBCF),
    onSecondary = Color(0xFF1F2638),
    tertiaryContainer = Color(0xFF5A3A00),
    onTertiaryContainer = Color(0xFFFFE9C7),
    background = Color(0xFF0D0F15),
    onBackground = Color(0xFFE6E8F0),
    surface = Color(0xFF181B24),
    onSurface = Color(0xFFE6E8F0),
    surfaceVariant = Color(0xFF232733),
    onSurfaceVariant = Color(0xFFA7ACBE),
    outlineVariant = Color(0xFF343A4C)
)

/**
 * Formas: retangulares com cantos arredondados (não em pílula).
 * Campos e botões: 12 dp. Cartões: 16 dp. Ícones em destaque: 20 dp.
 */
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun PocketDeskTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        shapes = AppShapes,
        content = content
    )
}
