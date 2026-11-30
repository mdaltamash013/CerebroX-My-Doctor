package com.example.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Full-screen luminous Aurora Backdrop:
 * Light Canvas (#F1EFFF) with indigo/pink/sky/violet ambient blobs;
 * Dark Canvas (#0F0E24) with deeper jewel-toned ambient blobs.
 */
@Composable
fun AuroraBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val config = LocalLiquidGlassConfig.current
    val baseColor = if (config.isDark) DarkNavyCanvas else LightAuroraCanvas

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val blobAlpha = if (config.enableGlassBlur) 1f else 0.72f

            if (!config.isDark) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(LightBlobIndigo.copy(alpha = 0.22f * blobAlpha), Color.Transparent),
                        center = Offset(w * 0.14f, h * 0.12f),
                        radius = w * 0.65f
                    ),
                    radius = w * 0.65f,
                    center = Offset(w * 0.14f, h * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(LightBlobPink.copy(alpha = 0.20f * blobAlpha), Color.Transparent),
                        center = Offset(w * 0.88f, h * 0.22f),
                        radius = w * 0.58f
                    ),
                    radius = w * 0.58f,
                    center = Offset(w * 0.88f, h * 0.22f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(LightBlobSky.copy(alpha = 0.20f * blobAlpha), Color.Transparent),
                        center = Offset(w * 0.20f, h * 0.74f),
                        radius = w * 0.62f
                    ),
                    radius = w * 0.62f,
                    center = Offset(w * 0.20f, h * 0.74f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(LightBlobViolet.copy(alpha = 0.18f * blobAlpha), Color.Transparent),
                        center = Offset(w * 0.85f, h * 0.85f),
                        radius = w * 0.60f
                    ),
                    radius = w * 0.60f,
                    center = Offset(w * 0.85f, h * 0.85f)
                )
            } else {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(DarkBlobIndigo.copy(alpha = 0.34f * blobAlpha), Color.Transparent),
                        center = Offset(w * 0.16f, h * 0.14f),
                        radius = w * 0.68f
                    ),
                    radius = w * 0.68f,
                    center = Offset(w * 0.16f, h * 0.14f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(DarkBlobMagenta.copy(alpha = 0.24f * blobAlpha), Color.Transparent),
                        center = Offset(w * 0.86f, h * 0.24f),
                        radius = w * 0.58f
                    ),
                    radius = w * 0.58f,
                    center = Offset(w * 0.86f, h * 0.24f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(DarkBlobCobalt.copy(alpha = 0.28f * blobAlpha), Color.Transparent),
                        center = Offset(w * 0.22f, h * 0.76f),
                        radius = w * 0.62f
                    ),
                    radius = w * 0.62f,
                    center = Offset(w * 0.22f, h * 0.76f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(DarkBlobViolet.copy(alpha = 0.26f * blobAlpha), Color.Transparent),
                        center = Offset(w * 0.84f, h * 0.84f),
                        radius = w * 0.60f
                    ),
                    radius = w * 0.60f,
                    center = Offset(w * 0.84f, h * 0.84f)
                )
            }
        }
        content()
    }
}

/**
 * Translucent Liquid Glass Surface with 78% -> 45% gradient in light mode,
 * translucent deep indigo in dark mode, 1dp specular top-left highlight border,
 * soft indigo-tinted drop shadow, and low-end device no-blur performance mode.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    tintOverride: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val config = LocalLiquidGlassConfig.current
    val fillBrush = when {
        tintOverride != null -> Brush.linearGradient(
            listOf(
                tintOverride.copy(alpha = if (config.enableGlassBlur) 0.90f else 0.96f),
                tintOverride.copy(alpha = if (config.enableGlassBlur) 0.78f else 0.92f)
            )
        )
        !config.isDark && config.enableGlassBlur -> Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.78f),
                Color.White.copy(alpha = 0.45f)
            )
        )
        !config.isDark && !config.enableGlassBlur -> Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.94f),
                Color(0xFFF6F4FF).copy(alpha = 0.90f)
            )
        )
        config.isDark && config.enableGlassBlur -> Brush.linearGradient(
            listOf(
                Color(0xFF1F1C4E).copy(alpha = 0.76f),
                Color(0xFF17153A).copy(alpha = 0.48f)
            )
        )
        else -> Brush.linearGradient(
            listOf(
                Color(0xFF1D1B46).copy(alpha = 0.94f),
                Color(0xFF161436).copy(alpha = 0.92f)
            )
        )
    }

    val specularBorder = if (!config.isDark) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.88f),
                Color(0xFF6366F1).copy(alpha = 0.16f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.24f),
                Color(0xFF818CF8).copy(alpha = 0.08f)
            )
        )
    }

    val shadowColor = if (!config.isDark) Color(0xFF4F46E5).copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.32f)

    Box(
        modifier = modifier
            .shadow(
                elevation = if (config.enableGlassBlur) 10.dp else 4.dp,
                shape = shape,
                ambientColor = shadowColor,
                spotColor = shadowColor
            )
            .clip(shape)
            .background(fillBrush)
            .border(width = 1.dp, brush = specularBorder, shape = shape),
        content = content
    )
}
