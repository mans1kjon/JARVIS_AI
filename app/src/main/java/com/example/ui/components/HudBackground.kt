package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.MidnightBlue
import com.example.ui.theme.VoidBlack

/**
 * Deep obsidian-navy atmospheric background with subtle polar radar rings,
 * faint coordinate grid lines, and tactical HUD corner brackets.
 */
@Composable
fun HudBackground(
    accentColor: Color = ArcCyan,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w * 0.5f, h * 0.28f)
            val maxDim = maxOf(w, h)

            // Base vertical obsidian-blue wash
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(VoidBlack, DeepNavy, VoidBlack)
                )
            )

            // Ambient upper core radial luminescence
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.14f),
                        MidnightBlue.copy(alpha = 0.45f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxDim * 0.62f
                ),
                radius = maxDim * 0.62f,
                center = center
            )

            // Subtle orthogonal telemetry grid
            val step = 48.dp.toPx()
            val gridColor = accentColor.copy(alpha = 0.035f)
            var x = 0f
            while (x <= w) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y <= h) {
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                y += step
            }

            // Concentric polar scan rings around the core anchor
            val ringColor = accentColor.copy(alpha = 0.055f)
            listOf(0.24f, 0.40f, 0.58f).forEach { factor ->
                drawCircle(
                    color = ringColor,
                    radius = w * factor,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }
        content()
    }
}
