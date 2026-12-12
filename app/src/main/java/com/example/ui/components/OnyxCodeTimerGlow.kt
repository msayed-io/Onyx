package com.example.ui.components

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.pluralStringResource
import com.example.R
import com.example.ui.theme.ThmanyahSansFamily
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Display-only renewal state tracker (scoped strictly to UI presentation).
 * Ensures the 900ms light-refill plays once on first appearance after app launch and once
 * whenever the code changes, without replaying on back/re-entry within the same step.
 */
private object TimerGlowDisplayTracker {
    private data class Entry(
        val lastCode: String,
        val lastRemaining: Int,
        val bornElapsedMs: Long,
        var lowEnteredElapsedMs: Long?
    )

    private val entries = ConcurrentHashMap<String, Entry>()

    fun resolveTiming(
        key: String,
        code: String,
        remainingSeconds: Int,
        isLow: Boolean,
        nowElapsedMs: Long
    ): Pair<Long, Long?> {
        val prev = entries[key]
        val born = if (prev == null || prev.lastCode != code || remainingSeconds > prev.lastRemaining) {
            nowElapsedMs
        } else {
            prev.bornElapsedMs
        }
        val lowStart = when {
            !isLow -> null
            prev?.lowEnteredElapsedMs != null && born == prev.bornElapsedMs -> prev.lowEnteredElapsedMs
            else -> nowElapsedMs
        }
        entries[key] = Entry(
            lastCode = code,
            lastRemaining = remainingSeconds,
            bornElapsedMs = born,
            lowEnteredElapsedMs = lowStart
        )
        return born to lowStart
    }
}

private val ColorHiDefault = Color(0xFFFFFFFF)
private val ColorEdgeDefault = Color(0xFFFF9A57)
private val ColorLowDefault = Color(0xFFF5EDE7).copy(alpha = 0.30f)
private val ColorGlowBgDefault = Color(0xFFE0661E)

private val ColorHiLow = Color(0xFFFFE3E7)
private val ColorEdgeLow = Color(0xFFFF6B82)
private val ColorGlowBgLow = Color(0xFFFF4D6A)

private const val REFILL_DURATION_MS = 900f
private const val BLUR_TO_FONT_RATIO = 0.24f
private val BreatheEasing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

internal data class TimerGlowStops(
    val bigP: Float,
    val textSpan: Float,
    val textPositions: FloatArray,
    val isSolidLow: Boolean,
    val glowSpan: Float,
    val glowPositions: FloatArray,
    val hasGlow: Boolean
)

internal fun computeDisplayedProgress(
    rawProgress: Float,
    elapsedSinceBornMs: Long,
    remainingSeconds: Int,
    period: Int,
    reducedMotion: Boolean
): Float {
    val safePeriod = period.coerceAtLeast(1)
    if (reducedMotion) {
        return (remainingSeconds.toFloat() / safePeriod.toFloat()).coerceIn(0f, 1f)
    }
    val k = (elapsedSinceBornMs.coerceAtLeast(0L).toFloat() / REFILL_DURATION_MS).coerceIn(0f, 1f)
    val inv = 1f - k
    val easeOutCubic = 1f - inv * inv * inv
    return (rawProgress.coerceIn(0f, 1f) * easeOutCubic).coerceIn(0f, 1f)
}

internal fun computeTimerGlowStops(displayedProgress: Float): TimerGlowStops {
    val bigP = 1.25f * displayedProgress - 0.08f
    val u0 = 0f
    val u1 = max(u0, bigP - 0.18f)
    val u2 = max(u1, bigP - 0.02f)
    val u3 = max(u2, bigP + 0.05f)
    val u4 = max(u3, 1f)
    val textSpan = u4.coerceAtLeast(1f)
    val textPositions = floatArrayOf(0f, u1 / textSpan, u2 / textSpan, u3 / textSpan, u4 / textSpan)

    val g0 = 0f
    val g1 = max(g0, bigP - 0.26f)
    val g2 = max(g1, bigP - 0.04f)
    val g3 = max(g2, bigP + 0.08f)
    val glowSpan = max(g3, 1f)
    val glowPositions = floatArrayOf(0f, g1 / glowSpan, g2 / glowSpan, g3 / glowSpan, 1f)

    return TimerGlowStops(
        bigP = bigP,
        textSpan = textSpan,
        textPositions = textPositions,
        isSolidLow = u3 <= 0f,
        glowSpan = glowSpan,
        glowPositions = glowPositions,
        hasGlow = g3 > 0f
    )
}

/**
 * Renders an existing formatted OTP code as the timer itself (display-only):
 * - Elapsed portion dims from left to right while remaining portion stays bright
 * - Soft warm edge glow drawn above the digits with Gaussian blur (0.24 * fontSize)
 * - 900ms easeOutCubic light-refill sweep on each code renewal / first launch
 * - <= 5s low-time palette shift + 1s easeInOut opacity breath (1.0 <-> 0.72)
 * - Optional radial elliptical halo behind the digits (detail hero mode)
 */
@Composable
fun OnyxCodeTimerGlow(
    accountKey: String,
    formattedCode: String,
    remainingSeconds: Int,
    period: Int,
    fontSize: TextUnit,
    fontWeight: FontWeight = FontWeight.Bold,
    letterSpacing: TextUnit = 1.sp,
    fontFamily: FontFamily = ThmanyahSansFamily,
    showHeroGlow: Boolean = false,
    heroGlowWidthPx: Float = 0f,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val fontFamilyResolver = LocalFontFamilyResolver.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val textMeasurer = rememberTextMeasurer()

    val style = remember(fontFamily, fontWeight, fontSize, letterSpacing) {
        TextStyle(
            fontFamily = fontFamily,
            fontWeight = fontWeight,
            fontSize = fontSize,
            letterSpacing = letterSpacing,
            fontFeatureSettings = "tnum"
        )
    }

    val layoutResult = remember(formattedCode, style) {
        textMeasurer.measure(
            text = AnnotatedString(formattedCode),
            style = style,
            maxLines = 1,
            softWrap = false,
            layoutDirection = LayoutDirection.Ltr
        )
    }

    val resolvedTypeface = remember(fontFamily, fontWeight, fontFamilyResolver) {
        @Suppress("UNCHECKED_CAST")
        fontFamilyResolver.resolve(fontFamily = fontFamily, fontWeight = fontWeight).value as Typeface
    }

    val fontSizePx = with(density) { fontSize.toPx() }
    val letterSpacingPx = with(density) { letterSpacing.toPx() }
    val blurRadiusPx = fontSizePx * BLUR_TO_FONT_RATIO

    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }

    val lifecycleStarted = remember { mutableLongStateOf(0L) }
    DisposableEffect(lifecycleOwner) {
        val update = {
            val started = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
            lifecycleStarted.longValue = if (started) 1L else 0L
        }
        update()
        val observer = LifecycleEventObserver { _, _ -> update() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Track per-frame elapsed clock ONLY inside Draw phase so nothing recomposes at 60fps.
    val frameClockMs = remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    val isActive = lifecycleStarted.longValue == 1L

    LaunchedEffect(isActive, reducedMotion) {
        if (!isActive || reducedMotion) return@LaunchedEffect
        while (true) {
            withInfiniteAnimationFrameNanos {
                frameClockMs.longValue = SystemClock.elapsedRealtime()
            }
        }
    }

    val widthDp = with(density) { layoutResult.size.width.toDp() }
    val heightDp = with(density) { layoutResult.size.height.toDp() }

    val glowPaint = remember(resolvedTypeface, fontSizePx, letterSpacingPx, blurRadiusPx) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = resolvedTypeface
            textSize = fontSizePx
            this.letterSpacing = if (fontSizePx > 0f) letterSpacingPx / fontSizePx else 0f
            fontFeatureSettings = "tnum"
            alpha = (0.75f * 255f).roundToInt()
            if (blurRadiusPx > 0.5f) {
                maskFilter = BlurMaskFilter(blurRadiusPx, BlurMaskFilter.Blur.NORMAL)
            }
        }
    }
    val heroPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val heroMatrix = remember { Matrix() }

    val remainingStateText = pluralStringResource(R.plurals.seconds_remaining_a11y, remainingSeconds, remainingSeconds)

    Canvas(
        modifier = modifier
            .size(width = widthDp, height = heightDp)
            .semantics {
                text = AnnotatedString(formattedCode)
                stateDescription = remainingStateText
            }
    ) {
        // Reading frameClockMs here only invalidates the Draw phase at 60fps (0 recompositions).
        val nowElapsedMs = if (reducedMotion) SystemClock.elapsedRealtime() else frameClockMs.longValue
        val safePeriod = period.coerceAtLeast(1)
        val periodMs = safePeriod * 1000L
        val wallNowMs = System.currentTimeMillis()
        val remMs = periodMs - (wallNowMs % periodMs)
        val waitingForNewCode = !reducedMotion && remainingSeconds <= 2 && remMs > periodMs - 1000L
        val ceilSec = if (waitingForNewCode) {
            remainingSeconds.coerceIn(1, safePeriod)
        } else {
            ceil(remMs / 1000.0).toInt().coerceIn(1, safePeriod)
        }
        val isLow = if (reducedMotion) remainingSeconds <= 5 else ceilSec <= 5

        val (bornElapsedMs, lowEnteredElapsedMs) = TimerGlowDisplayTracker.resolveTiming(
            key = accountKey,
            code = formattedCode,
            remainingSeconds = remainingSeconds,
            isLow = isLow,
            nowElapsedMs = nowElapsedMs
        )

        val rawProgress = if (waitingForNewCode) {
            0f
        } else {
            (remMs.toFloat() / periodMs.toFloat()).coerceIn(0f, 1f)
        }
        val displayedProgress = computeDisplayedProgress(
            rawProgress = rawProgress,
            elapsedSinceBornMs = nowElapsedMs - bornElapsedMs,
            remainingSeconds = remainingSeconds,
            period = safePeriod,
            reducedMotion = reducedMotion
        )

        val stops = computeTimerGlowStops(displayedProgress)
        val hi = if (isLow) ColorHiLow else ColorHiDefault
        val edge = if (isLow) ColorEdgeLow else ColorEdgeDefault
        val lo = ColorLowDefault

        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Optional background elliptical halo behind the digits (CodeDetailScreen only)
        if (showHeroGlow) {
            val haloColor = if (isLow) ColorGlowBgLow else ColorGlowBgDefault
            val haloOpacity = (0.3f + 0.7f * displayedProgress).coerceIn(0f, 1f)
            val haloWidth = if (heroGlowWidthPx > 0f) heroGlowWidthPx else w * 2.2f
            val haloHeight = fontSizePx * 4f
            val rx = (haloWidth * 0.5f).coerceAtLeast(1f)
            val ry = (haloHeight * 0.5f).coerceAtLeast(1f)
            val cx = w * 0.5f
            val cy = h * 0.5f + fontSizePx * 0.45f

            val radialShader = RadialGradient(
                0f, 0f, 1f,
                intArrayOf(
                    haloColor.copy(alpha = 0.16f * haloOpacity).toArgb(),
                    haloColor.copy(alpha = 0f).toArgb()
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            heroMatrix.reset()
            heroMatrix.setScale(rx, ry)
            heroMatrix.postTranslate(cx, cy)
            radialShader.setLocalMatrix(heroMatrix)
            heroPaint.shader = radialShader
            drawContext.canvas.nativeCanvas.drawOval(
                cx - rx, cy - ry, cx + rx, cy + ry,
                heroPaint
            )
        }

        // Breathing alpha wraps both digits & glow layers together during last <= 5s
        val breatheAlpha = if (isLow && !reducedMotion && lowEnteredElapsedMs != null) {
            val cyclePos = ((nowElapsedMs - lowEnteredElapsedMs).coerceAtLeast(0L) % 1000L) / 1000f
            val tri = if (cyclePos <= 0.5f) cyclePos * 2f else (1f - cyclePos) * 2f
            val eased = BreatheEasing.transform(tri)
            1f - 0.28f * eased
        } else {
            1f
        }

        val nativeCanvas = drawContext.canvas.nativeCanvas
        val needsLayer = breatheAlpha < 0.999f
        val saveCount = if (needsLayer) {
            val pad = blurRadiusPx * 2.5f + 4f
            @Suppress("DEPRECATION")
            nativeCanvas.saveLayerAlpha(
                -pad, -pad, w + pad, h + pad,
                (breatheAlpha * 255f).roundToInt().coerceIn(0, 255)
            )
        } else {
            0
        }

        // Layer 1: Digits clipped with extended CSS-matched linear-gradient (to left: 0% right -> 100% left)
        val textShader = if (stops.isSolidLow) {
            val loArgb = lo.toArgb()
            LinearGradient(w, 0f, 0f, 0f, intArrayOf(loArgb, loArgb), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
        } else {
            LinearGradient(
                w, 0f,
                w * (1f - stops.textSpan), 0f,
                intArrayOf(hi.toArgb(), hi.toArgb(), edge.toArgb(), lo.toArgb(), lo.toArgb()),
                stops.textPositions,
                Shader.TileMode.CLAMP
            )
        }
        val textBrush = ShaderBrush(textShader)
        layoutResult.multiParagraph.paint(canvas = drawContext.canvas, brush = textBrush)

        // Layer 2: Blurred glow duplicate drawn ABOVE the digits (unclipped)
        if (stops.hasGlow && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val eTransparentArgb = edge.copy(alpha = 0f).toArgb()
            val eArgb = edge.toArgb()
            glowPaint.shader = LinearGradient(
                w, 0f,
                w * (1f - stops.glowSpan), 0f,
                intArrayOf(eTransparentArgb, eTransparentArgb, eArgb, eTransparentArgb, eTransparentArgb),
                stops.glowPositions,
                Shader.TileMode.CLAMP
            )
            val glowMeasuredW = glowPaint.measureText(formattedCode)
            val glowX = (w - glowMeasuredW) * 0.5f
            nativeCanvas.drawText(formattedCode, glowX, layoutResult.firstBaseline, glowPaint)
        }

        if (needsLayer) {
            nativeCanvas.restoreToCount(saveCount)
        }
    }
}

private fun isReducedMotionEnabled(context: Context): Boolean {
    val scale = runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }.getOrDefault(1f)
    if (scale == 0f) return true
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !ValueAnimator.areAnimatorsEnabled()
}
