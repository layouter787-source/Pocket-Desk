package com.pocketdesk.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Glassmorphism leve: superfícies translúcidas sobre um fundo com brilhos suaves
 * e borda fina clara. É transparência, não desfoque real do que está atrás.
 */
private const val GLASS_ALPHA = 0.72f

@Composable
fun glassColor(): Color = MaterialTheme.colorScheme.surface.copy(alpha = GLASS_ALPHA)

@Composable
fun glassCardColors(): CardColors = CardDefaults.cardColors(containerColor = glassColor())

@Composable
fun glassBorder(): BorderStroke {
    val dark = isSystemInDarkTheme()
    val color = if (dark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.90f)
    return BorderStroke(1.dp, color)
}

@Composable
fun GlassBackground(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val base = MaterialTheme.colorScheme.background
    val blobA = MaterialTheme.colorScheme.primary.copy(alpha = if (dark) 0.30f else 0.22f)
    val blobB = Color(0xFF14B8A6).copy(alpha = if (dark) 0.20f else 0.16f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(base)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(blobA, Color.Transparent),
                        center = Offset(size.width * 0.10f, size.height * 0.05f),
                        radius = size.width * 1.0f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(blobB, Color.Transparent),
                        center = Offset(size.width * 0.95f, size.height * 0.75f),
                        radius = size.width * 1.1f
                    )
                )
            }
    ) {
        content()
    }
}
