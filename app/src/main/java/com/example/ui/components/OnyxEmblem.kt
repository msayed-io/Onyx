package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Label

/**
 * Pure transparent-background (cutout) sculpted organic Onyx vault crest.
 * Mirrors the exact flat crisp #FFFFFF negative-space silhouette philosophy of the brand identity
 * with zero backing box, border, or opaque fill — floating cleanly over any textured surface.
 */
@Composable
fun OnyxEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = Label,
    strokeWidth: Float = 3.2f,
    showOuterRing: Boolean = false
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.44f

        fun px(x: Float) = cx + x * r
        fun py(y: Float) = cy + y * r

        val crestPath = Path().apply {
            moveTo(px(0.00f), py(-0.50f))
            cubicTo(px(0.18f), py(-0.50f), px(0.30f), py(-0.66f), px(0.50f), py(-0.64f))
            cubicTo(px(0.70f), py(-0.62f), px(0.80f), py(-0.36f), px(0.74f), py(-0.10f))
            cubicTo(px(0.68f), py(0.12f), px(0.50f), py(0.16f), px(0.42f), py(0.42f))
            cubicTo(px(0.35f), py(0.64f), px(0.20f), py(0.68f), px(0.00f), py(0.68f))
            cubicTo(px(-0.20f), py(0.68f), px(-0.35f), py(0.64f), px(-0.42f), py(0.42f))
            cubicTo(px(-0.50f), py(0.16f), px(-0.68f), py(0.12f), px(-0.74f), py(-0.10f))
            cubicTo(px(-0.80f), py(-0.36f), px(-0.70f), py(-0.62f), px(-0.50f), py(-0.64f))
            cubicTo(px(-0.30f), py(-0.66f), px(-0.18f), py(-0.50f), px(0.00f), py(-0.50f))
            close()
        }

        // Proportional bold continuous contour stroke (~20% of normalized radius)
        val contourStroke = (r * 0.30f).coerceAtLeast(strokeWidth)

        drawPath(
            path = crestPath,
            color = tint,
            style = Stroke(
                width = contourStroke,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

/**
 * Pure transparent-background (cutout) hero Onyx logo floating directly above
 * the grained burnt-copper-orange atmospheric glow — zero enclosing box or border.
 */
@Composable
fun OnyxHeroLogo(
    size: Dp = 112.dp,
    cornerRadius: Dp? = null,
    modifier: Modifier = Modifier
) {
    OnyxEmblem(
        size = size,
        tint = Label,
        strokeWidth = 6f,
        modifier = modifier
    )
}
