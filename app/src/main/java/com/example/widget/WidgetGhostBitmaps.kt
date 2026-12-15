package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import androidx.annotation.VisibleForTesting
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.roundToInt

/**
 * Pre-renders tiny static blurred placeholder bitmaps ("888 888" / "888\n888")
 * matching `widgets-live.html` ghost styling inside Android `RemoteViews`.
 *
 * Strictly static & non-secret: never renders real OTP digits and stays under
 * ~92 KB per bitmap (< 7% of system_server's 6 * w * h per-widget ceiling).
 */
object WidgetGhostBitmaps {

    internal const val LARGE_WIDTH_PX = 260
    internal const val LARGE_HEIGHT_PX = 88
    internal const val SMALL_WIDTH_PX = 168
    internal const val SMALL_HEIGHT_PX = 124

    private val cachedLarge = AtomicReference<Bitmap?>(null)
    private val cachedSmall = AtomicReference<Bitmap?>(null)

    fun getLargeGhostBitmap(context: Context): Bitmap {
        cachedLarge.get()?.takeIf { !it.isRecycled }?.let { return it }
        val rendered = renderLargeGhostBitmap(context)
        cachedLarge.set(rendered)
        return rendered
    }

    fun getSmallGhostBitmap(context: Context): Bitmap {
        cachedSmall.get()?.takeIf { !it.isRecycled }?.let { return it }
        val rendered = renderSmallGhostBitmap(context)
        cachedSmall.set(rendered)
        return rendered
    }

    @VisibleForTesting
    internal fun clearCacheForTesting() {
        cachedLarge.getAndSet(null)?.recycle()
        cachedSmall.getAndSet(null)?.recycle()
    }

    private fun renderLargeGhostBitmap(context: Context): Bitmap {
        val bitmap = Bitmap.createBitmap(LARGE_WIDTH_PX, LARGE_HEIGHT_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = createGhostPaint(context, textSizePx = 44f, blurRadiusPx = 7.5f, widthPx = LARGE_WIDTH_PX)
        val fm = paint.fontMetrics
        val baseline = LARGE_HEIGHT_PX * 0.5f - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText("888 888", LARGE_WIDTH_PX * 0.5f, baseline, paint)
        return bitmap
    }

    private fun renderSmallGhostBitmap(context: Context): Bitmap {
        val bitmap = Bitmap.createBitmap(SMALL_WIDTH_PX, SMALL_HEIGHT_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = createGhostPaint(context, textSizePx = 38f, blurRadiusPx = 6.5f, widthPx = SMALL_WIDTH_PX)
        val fm = paint.fontMetrics
        val singleLineHeight = fm.descent - fm.ascent
        val lineGap = 4f
        val lineStep = singleLineHeight * 0.88f + lineGap
        val midY = SMALL_HEIGHT_PX * 0.5f - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText("888", SMALL_WIDTH_PX * 0.5f, midY - lineStep * 0.5f, paint)
        canvas.drawText("888", SMALL_WIDTH_PX * 0.5f, midY + lineStep * 0.5f, paint)
        return bitmap
    }

    private fun createGhostPaint(
        context: Context,
        textSizePx: Float,
        blurRadiusPx: Float,
        widthPx: Int
    ): Paint {
        val font = runCatching {
            ResourcesCompat.getFont(context, R.font.thmanyah_sans_regular)
        }.getOrNull() ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        val boldTypeface = Typeface.create(font, Typeface.BOLD)

        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            textSize = textSizePx
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.02f
            fontFeatureSettings = "tnum"
            alpha = (0.88f * 255f).roundToInt()
            maskFilter = BlurMaskFilter(blurRadiusPx, BlurMaskFilter.Blur.NORMAL)
            shader = LinearGradient(
                widthPx.toFloat(),
                0f,
                0f,
                0f,
                intArrayOf(0xFFFFC08A.toInt(), 0xFFFF9A57.toInt(), 0xFFFF7A2B.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
    }
}
