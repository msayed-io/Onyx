package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.util.DisplayMetrics
import androidx.annotation.VisibleForTesting
import com.example.ui.components.computeTimerGlowStops
import kotlin.math.roundToInt

/**
 * Generates blurred ghost digits bitmaps (`"888 888"` for Large, `"888\n888"` for Small)
 * strictly below 100 KB each so launcher Binder IPC limits are never exceeded, while matching
 * the `widgets-live.html` ghost gradient (`--hi:#FFC08A`, `--e:#FF7A2B`, `--lo:#4DF5EDE7`)
 * and `BlurMaskFilter` halo (`blur(7)` Large, `blur(6)` Small) at draw time.
 *
 * Never uses fake `<= 5s` crimson color in locked/static ghosts.
 */
object WidgetGhostBitmaps {

    private const val LARGE_WIDTH_PX = 248
    private const val LARGE_HEIGHT_PX = 80
    private const val SMALL_WIDTH_PX = 150
    private const val SMALL_HEIGHT_PX = 100

    private const val GHOST_COLOR_HI = 0xFFFFC08A.toInt()
    private const val GHOST_COLOR_EDGE = 0xFFFF7A2B.toInt()
    private const val GHOST_COLOR_LO = 0x4DF5EDE7

    // Default snapshot at p = 0.72 so ghost always displays the warm gradient sweep
    private const val DEFAULT_SNAPSHOT_PROGRESS = 0.72f

    @Volatile
    private var cachedLargeBitmap: Bitmap? = null

    @Volatile
    private var cachedSmallBitmap: Bitmap? = null

    fun getLargeGhostBitmap(
        context: Context,
        snapshotProgress: Float = DEFAULT_SNAPSHOT_PROGRESS
    ): Bitmap {
        if (snapshotProgress == DEFAULT_SNAPSHOT_PROGRESS) {
            cachedLargeBitmap?.let { if (!it.isRecycled) return it }
        }
        return buildLargeGhostBitmap(context, snapshotProgress).also {
            if (snapshotProgress == DEFAULT_SNAPSHOT_PROGRESS) cachedLargeBitmap = it
        }
    }

    fun getSmallGhostBitmap(
        context: Context,
        snapshotProgress: Float = DEFAULT_SNAPSHOT_PROGRESS
    ): Bitmap {
        if (snapshotProgress == DEFAULT_SNAPSHOT_PROGRESS) {
            cachedSmallBitmap?.let { if (!it.isRecycled) return it }
        }
        return buildSmallGhostBitmap(context, snapshotProgress).also {
            if (snapshotProgress == DEFAULT_SNAPSHOT_PROGRESS) cachedSmallBitmap = it
        }
    }

    @VisibleForTesting
    internal fun clearCacheForTesting() {
        cachedLargeBitmap = null
        cachedSmallBitmap = null
    }

    private fun buildLargeGhostBitmap(context: Context, progress: Float): Bitmap {
        // 248 * 80 * 4 = 79,360 bytes (< 100 KB)
        val bitmap = Bitmap.createBitmap(LARGE_WIDTH_PX, LARGE_HEIGHT_PX, Bitmap.Config.ARGB_8888).apply {
            density = DisplayMetrics.DENSITY_XHIGH
        }
        val canvas = Canvas(bitmap)
        val w = LARGE_WIDTH_PX.toFloat()
        val h = LARGE_HEIGHT_PX.toFloat()
        val typeface = WidgetCanvasRenderer.getBoldTypeface(context)

        val stops = computeTimerGlowStops(progress.coerceIn(0.15f, 1f))
        val text = "888 888"

        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = 42f
            letterSpacing = 0.02f
            fontFeatureSettings = "tnum"
            textAlign = Paint.Align.CENTER
        }
        val measuredW = basePaint.measureText(text).coerceAtLeast(1f)
        val leftX = (w - measuredW) * 0.5f
        val rightX = leftX + measuredW

        val fm = basePaint.fontMetrics
        val baseline = h * 0.5f - (fm.ascent + fm.descent) * 0.5f

        // Layer 1: Ghost blurred digits (.big .ghost: filter: blur(7px); opacity: .9)
        val ghostPaint = Paint(basePaint).apply {
            alpha = (0.90f * 255f).roundToInt()
            maskFilter = BlurMaskFilter(7f, BlurMaskFilter.Blur.NORMAL)
            shader = LinearGradient(
                rightX, 0f,
                rightX - measuredW * stops.textSpan, 0f,
                intArrayOf(GHOST_COLOR_HI, GHOST_COLOR_HI, GHOST_COLOR_EDGE, GHOST_COLOR_LO, GHOST_COLOR_LO),
                stops.textPositions,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawText(text, w * 0.5f, baseline, ghostPaint)

        // Layer 2: Edge aura glow (.ghost .otp::before: opacity: 1; filter: blur(10px))
        if (stops.hasGlow) {
            val eTransparent = GHOST_COLOR_EDGE and 0x00FFFFFF
            val auraPaint = Paint(basePaint).apply {
                alpha = 255
                maskFilter = BlurMaskFilter(10f, BlurMaskFilter.Blur.NORMAL)
                shader = LinearGradient(
                    rightX, 0f,
                    rightX - measuredW * stops.glowSpan, 0f,
                    intArrayOf(eTransparent, eTransparent, GHOST_COLOR_EDGE, eTransparent, eTransparent),
                    stops.glowPositions,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawText(text, w * 0.5f, baseline, auraPaint)
        }

        return bitmap
    }

    private fun buildSmallGhostBitmap(context: Context, progress: Float): Bitmap {
        // 150 * 100 * 4 = 60,000 bytes (< 100 KB)
        val bitmap = Bitmap.createBitmap(SMALL_WIDTH_PX, SMALL_HEIGHT_PX, Bitmap.Config.ARGB_8888).apply {
            density = DisplayMetrics.DENSITY_XHIGH
        }
        val canvas = Canvas(bitmap)
        val w = SMALL_WIDTH_PX.toFloat()
        val h = SMALL_HEIGHT_PX.toFloat()
        val typeface = WidgetCanvasRenderer.getBoldTypeface(context)

        val stops = computeTimerGlowStops(progress.coerceIn(0.15f, 1f))
        val lineText = "888"

        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = 26f
            letterSpacing = 0.02f
            fontFeatureSettings = "tnum"
            textAlign = Paint.Align.CENTER
        }
        val measuredW = basePaint.measureText(lineText).coerceAtLeast(1f)
        val leftX = (w - measuredW) * 0.5f
        val rightX = leftX + measuredW

        val fm = basePaint.fontMetrics
        val lineStep = 28f
        val centerOffset = -(fm.ascent + fm.descent) * 0.5f
        val line1Y = h * 0.5f - lineStep * 0.5f + centerOffset
        val line2Y = h * 0.5f + lineStep * 0.5f + centerOffset

        val ghostPaint = Paint(basePaint).apply {
            alpha = (0.90f * 255f).roundToInt()
            maskFilter = BlurMaskFilter(6f, BlurMaskFilter.Blur.NORMAL)
            shader = LinearGradient(
                rightX, 0f,
                rightX - measuredW * stops.textSpan, 0f,
                intArrayOf(GHOST_COLOR_HI, GHOST_COLOR_HI, GHOST_COLOR_EDGE, GHOST_COLOR_LO, GHOST_COLOR_LO),
                stops.textPositions,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawText(lineText, w * 0.5f, line1Y, ghostPaint)
        canvas.drawText(lineText, w * 0.5f, line2Y, ghostPaint)

        if (stops.hasGlow) {
            val eTransparent = GHOST_COLOR_EDGE and 0x00FFFFFF
            val auraPaint = Paint(basePaint).apply {
                alpha = 255
                maskFilter = BlurMaskFilter(7.5f, BlurMaskFilter.Blur.NORMAL)
                shader = LinearGradient(
                    rightX, 0f,
                    rightX - measuredW * stops.glowSpan, 0f,
                    intArrayOf(eTransparent, eTransparent, GHOST_COLOR_EDGE, eTransparent, eTransparent),
                    stops.glowPositions,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawText(lineText, w * 0.5f, line1Y, auraPaint)
            canvas.drawText(lineText, w * 0.5f, line2Y, auraPaint)
        }

        return bitmap
    }
}
