package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Shader
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CardBorderBottom
import com.example.ui.theme.CardBorderTop
import com.example.ui.theme.OnyxGlowDeep
import com.example.ui.theme.OnyxGlowMid
import com.example.ui.theme.OnyxGlowPeak
import com.example.ui.theme.SecondarySystemBackground
import com.example.ui.theme.SystemBackground
import com.example.ui.theme.TertiarySystemBackground

/**
 * Deterministic 192x192 fine, understated tileable mineral grain bitmap for the
 * background layer only. Kept calm and subtle so the texture supports the UI
 * without overpowering screens or cards.
 */
private object OnyxGrainCache {
    private val bitmap: Bitmap by lazy {
        val size = 192
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        var state = 0x6A09E667L
        for (i in pixels.indices) {
            state = state xor (state shl 13)
            state = state xor (state ushr 7)
            state = state xor (state shl 17)
            val v = (state ushr 24 and 0xFFL).toInt()
            val v2 = (state ushr 16 and 0xFFL).toInt()
            pixels[i] = when {
                v > 228 -> {
                    // Calm fine mineral speck
                    val a = ((v - 228) * 0.72f).toInt().coerceIn(5, 19)
                    (a shl 24) or (0xF2 shl 16) or (0xD6 shl 8) or 0xC4
                }
                v < 34 -> {
                    // Gentle dark stipple pit
                    val a = ((34 - v) * 0.85f).toInt().coerceIn(6, 26)
                    (a shl 24) or (0x06 shl 16) or (0x03 shl 8) or 0x02
                }
                v2 > 240 -> {
                    // Very faint warm copper micro-fleck
                    val a = 10
                    (a shl 24) or (0xDA shl 16) or (0x5A shl 8) or 0x16
                }
                else -> 0x00000000
            }
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        bmp
    }

    val tileShader: BitmapShader by lazy {
        BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }
}

/**
 * Full-screen atmospheric background featuring:
 * 1. Deep obsidian-espresso base (#100B09)
 * 2. Compact upper burnt copper-orange gradient glow confined to the top band (~top 25–30%)
 * 3. Calm, understated GPU-tiled fine grain applied strictly to the background beneath cards
 */
@Composable
fun OnyxAtmosphericBackground(
    modifier: Modifier = Modifier,
    topGlowIntensity: Float = 1.0f,
    hasLowerAmbientGlow: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val grainPaint = remember {
        android.graphics.Paint().apply {
            shader = OnyxGrainCache.tileShader
            isFilterBitmap = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SystemBackground)
            .drawBehind {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@drawBehind

                // Compact top radial glow strictly hugging the upper area (fades out cleanly before mid-screen)
                val glowRadius = minOf(w * 0.92f, h * 0.34f).coerceAtLeast(1f)
                drawRect(
                    brush = Brush.radialGradient(
                        0.0f to OnyxGlowPeak.copy(alpha = (0.38f * topGlowIntensity).coerceIn(0f, 0.50f)),
                        0.45f to OnyxGlowMid.copy(alpha = (0.34f * topGlowIntensity).coerceIn(0f, 0.45f)),
                        0.82f to OnyxGlowDeep.copy(alpha = (0.18f * topGlowIntensity).coerceIn(0f, 0.30f)),
                        1.0f to Color.Transparent,
                        center = Offset(w * 0.5f, h * 0.02f),
                        radius = glowRadius
                    )
                )

                // Tight top-edge atmospheric wash fading out within the top 24% of the screen
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to OnyxGlowPeak.copy(alpha = (0.18f * topGlowIntensity).coerceIn(0f, 0.26f)),
                        0.12f to OnyxGlowMid.copy(alpha = (0.11f * topGlowIntensity).coerceIn(0f, 0.18f)),
                        0.26f to Color.Transparent
                    )
                )

                if (hasLowerAmbientGlow) {
                    // Subtle mid-upper halo behind the hero emblem without lighting the bottom
                    drawRect(
                        brush = Brush.radialGradient(
                            0.0f to OnyxGlowPeak.copy(alpha = 0.16f),
                            0.55f to OnyxGlowMid.copy(alpha = 0.08f),
                            1.0f to Color.Transparent,
                            center = Offset(w * 0.5f, h * 0.36f),
                            radius = w * 0.65f
                        )
                    )
                }

                // Calm fine grain overlay (background layer only)
                drawIntoCanvas { canvas ->
                    canvas.nativeCanvas.drawRect(0f, 0f, w, h, grainPaint)
                }
            },
        content = content
    )
}

/**
 * Clean, smooth elevated card surface sitting distinctly ABOVE the grained background
 * (no grain texture on cards; crisp solid/gradient obsidian-espresso surface with subtle copper rim).
 */
fun Modifier.onyxCardSurface(
    shape: Shape = CardShape,
    elevated: Boolean = false
): Modifier {
    val topCol = if (elevated) TertiarySystemBackground else SecondarySystemBackground
    val botCol = if (elevated) Color(0xFF231611) else Color(0xFF170F0C)

    return this
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(colors = listOf(topCol, botCol)),
            shape = shape
        )
        .border(
            width = 0.75.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    CardBorderTop,
                    CardBorderBottom
                )
            ),
            shape = shape
        )
}
