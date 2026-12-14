package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.DarkEmerald
import com.example.ui.theme.DeepForest
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SecondaryForest

/**
 * Full-screen atmospheric deep emerald backdrop with controlled radial emerald/teal light sources
 * and subtle warm gold luminance. Zero expensive runtime render-node blur so mid-range Android
 * devices stay at a smooth 60fps while preserving Liquid Glass depth.
 */
@Composable
fun LiquidGlassBackground(
    modifier: Modifier = Modifier,
    showWarmGoldAccent: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to DarkEmerald,
                        0.38f to DeepForest,
                        0.76f to Color(0xFF061510),
                        1.0f to DeepForest,
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Top-right soft emerald studio light pool
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        EmeraldAccent.copy(alpha = 0.22f),
                        SecondaryForest.copy(alpha = 0.14f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.10f),
                    radius = size.width * 0.82f,
                ),
                center = Offset(size.width * 0.88f, size.height * 0.10f),
                radius = size.width * 0.82f,
            )

            // Mid-left deep teal-emerald diffused glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SecondaryForest.copy(alpha = 0.34f),
                        DarkEmerald.copy(alpha = 0.12f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.08f, size.height * 0.44f),
                    radius = size.width * 0.78f,
                ),
                center = Offset(size.width * 0.08f, size.height * 0.44f),
                radius = size.width * 0.78f,
            )

            // Subtle champagne gold ambient glint near bottom-right
            if (showWarmGoldAccent) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GoldAccent.copy(alpha = 0.08f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.78f, size.height * 0.82f),
                        radius = size.width * 0.65f,
                    ),
                    center = Offset(size.width * 0.78f, size.height * 0.82f),
                    radius = size.width * 0.65f,
                )
            }
        }
        content()
    }
}
