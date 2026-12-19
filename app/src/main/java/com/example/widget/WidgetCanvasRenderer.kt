package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.util.DisplayMetrics
import androidx.compose.ui.graphics.asAndroidPath
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.brandicons.BrandIconRegistry
import com.example.brandicons.BrandIconSpec
import com.example.brandicons.BrandVectorPathCache
import com.example.data.AccountIconBitmapCache
import com.example.ui.components.computeDisplayedProgress
import com.example.ui.components.computeTimerGlowStops
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Android Canvas/Paint renderer for Onyx widget chrome, SVG icons, monogram dots,
 * and live TOTP glowing digits — matching `widgets-live.html` 1:1 without `setAlpha` or
 * `setScaleX` RemoteViews reflection calls that fail on Android 10 (API 29).
 */
object WidgetCanvasRenderer {

    private const val BITMAP_DENSITY_2X = DisplayMetrics.DENSITY_XHIGH

    private const val COLOR_CARD_BASE = 0xFF0B0908.toInt()
    private const val COLOR_WASH_LOCKED = 0x1AFF6E14 // rgba(255,110,20,.10)
    private const val COLOR_WASH_OPEN = 0x38FF6E14   // rgba(255,110,20,.22)

    private const val COLOR_ICON_DEFAULT = 0xFFFF9A57.toInt()
    private const val COLOR_ICON_LOW = 0xFFFF6B82.toInt()
    private const val COLOR_SHADOW_DROP = 0xF2000000.toInt() // rgba(0,0,0,.95)
    private const val COLOR_SHADOW_GLOW = 0xD9000000.toInt() // rgba(0,0,0,.85)

    private const val COLOR_LETTER_BG = 0xFF2A2420.toInt()
    private const val COLOR_LETTER_BORDER = 0x29FFFFFF // rgba(255,255,255,.16)
    private const val COLOR_LETTER_TEXT = 0xFFF6EDE4.toInt()
    private const val COLOR_DOT_EMPTY = 0xFF2A2420.toInt()
    private const val COLOR_AVATAR_GRADIENT_TOP = 0xFF2A2420.toInt()
    private const val COLOR_AVATAR_GRADIENT_BOTTOM = 0xFF201410.toInt()
    private const val COLOR_AVATAR_BORDER_TOP = 0x33FFFFFF
    private const val COLOR_AVATAR_BORDER_BOTTOM = 0x14DA5A16
    private const val COLOR_SLOT_ACTIVE_BORDER_TOP = 0xCCFF9A57.toInt()
    private const val COLOR_SLOT_ACTIVE_BORDER_BOTTOM = 0x66DA5A16
    private const val MAX_AVATAR_CACHE_ENTRIES = 96

    private const val COLOR_HI_DEFAULT = 0xFFFFFFFF.toInt()
    private const val COLOR_EDGE_DEFAULT = 0xFFFF9A57.toInt()
    private const val COLOR_HI_LOW = 0xFFFFE3E7.toInt()
    private const val COLOR_EDGE_LOW = 0xFFFF6B82.toInt()
    private const val COLOR_LO_DEFAULT = 0x4DF5EDE7 // rgba(245,237,231,.30)

    private const val REFILL_DURATION_MS = 900L

    private val cardBgCache = ConcurrentHashMap<String, Bitmap>()
    private val unlockIconCache = ConcurrentHashMap<String, Bitmap>()
    private val headerLetterCache = ConcurrentHashMap<String, Bitmap>()
    private val headerAvatarCache = ConcurrentHashMap<String, Bitmap>()
    private val slotDotCache = ConcurrentHashMap<String, Bitmap>()
    private val slotAvatarCache = ConcurrentHashMap<String, Bitmap>()

    @Volatile
    private var cachedBoldTypeface: Typeface? = null

    fun clearCacheForTesting() {
        cardBgCache.clear()
        unlockIconCache.clear()
        headerLetterCache.clear()
        headerAvatarCache.clear()
        slotDotCache.clear()
        slotAvatarCache.clear()
    }

    internal fun getBoldTypeface(context: Context): Typeface {
        cachedBoldTypeface?.let { return it }
        val base = runCatching {
            ResourcesCompat.getFont(context, R.font.thmanyah_sans_regular)
        }.getOrNull() ?: Typeface.DEFAULT
        return Typeface.create(base, Typeface.BOLD).also { cachedBoldTypeface = it }
    }

    /**
     * Renders the 155deg 1dp outer rim (38dp corner) + #0B0908 inner surface (37dp corner)
     * + bottom-left elliptical radial copper wash (`90% 120% at 0% 100%`).
     */
    fun getCardBackgroundBitmap(isLarge: Boolean, isOpen: Boolean): Bitmap {
        val key = "${if (isLarge) "L" else "S"}_${if (isOpen) "O" else "C"}"
        cardBgCache[key]?.let { if (!it.isRecycled) return it }

        val w: Int
        val h: Int
        val scale: Float
        if (isLarge) {
            scale = 1.2f
            w = 420 // 350 * 1.2 -> 336 KB
            h = 204 // 170 * 1.2 -> aspect 2.0588:1
        } else {
            scale = 1.3f
            w = 220 // ~169 * 1.3 -> 193 KB
            h = 220 // aspect 1:1
        }

        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            density = BITMAP_DENSITY_2X
        }
        val canvas = Canvas(bitmap)
        val wf = w.toFloat()
        val hf = h.toFloat()

        // 1. Outer rim: 155deg linear gradient (rounded 38)
        val outerRadius = 38f * scale
        val outerRect = RectF(0f, 0f, wf, hf)
        val rad155 = Math.toRadians(155.0)
        val dx = sin(rad155).toFloat()
        val dy = (-cos(rad155)).toFloat()
        val gradLen = abs(wf * dx) + abs(hf * dy)
        val cx = wf * 0.5f
        val cy = hf * 0.5f

        val rimColors = if (isOpen) {
            intArrayOf(0x57FFFFFF, 0x0DFFFFFF, 0x52FF8A3D)
        } else {
            intArrayOf(0x47FFFFFF, 0x0AFFFFFF, 0x1AFFFFFF)
        }
        val rimStops = if (isOpen) {
            floatArrayOf(0f, 0.38f, 1f)
        } else {
            floatArrayOf(0f, 0.40f, 1f)
        }
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - dx * gradLen * 0.5f,
                cy - dy * gradLen * 0.5f,
                cx + dx * gradLen * 0.5f,
                cy + dy * gradLen * 0.5f,
                rimColors,
                rimStops,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(outerRect, outerRadius, outerRadius, rimPaint)

        // 2. Inner card clipped to 37dp rounded rect inset by 1dp rim
        val pad = 1f * scale
        val innerRadius = 37f * scale
        val innerRect = RectF(pad, pad, wf - pad, hf - pad)
        val innerPath = Path().apply {
            addRoundRect(innerRect, innerRadius, innerRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(innerPath)

        // Base #0B0908 obsidian surface
        canvas.drawColor(COLOR_CARD_BASE)

        // Bottom-left radial elliptical wash: radial-gradient(90% 120% at 0% 100%, ...)
        val washColor = if (isOpen) COLOR_WASH_OPEN else COLOR_WASH_LOCKED
        val rx = (wf * 0.90f).coerceAtLeast(1f)
        val ry = (hf * 1.20f).coerceAtLeast(1f)
        val radial = RadialGradient(
            0f,
            0f,
            1f,
            intArrayOf(washColor, 0x00FF6E14, 0x00FF6E14),
            floatArrayOf(0f, 0.60f, 1f),
            Shader.TileMode.CLAMP
        )
        val matrix = Matrix().apply {
            setScale(rx, ry)
            postTranslate(0f, hf)
        }
        radial.setLocalMatrix(matrix)
        val washPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = radial }
        canvas.drawRect(innerRect, washPaint)

        canvas.restore()
        cardBgCache[key] = bitmap
        return bitmap
    }

    /**
     * Renders the 58dp x 58dp touch-box icon containing either the 36dp fingerprint (Large)
     * or 30dp padlock (Small) with exact SVG paths, strokeWidth=1.8, and soft double dark
     * drop shadows (`0 2 3 .95` + `0 0 10 .85`) — ZERO black outline around strokes.
     */
    fun getUnlockIconBitmap(isLarge: Boolean, isLow: Boolean = false): Bitmap {
        val key = "${if (isLarge) "L" else "S"}_${if (isLow) "low" else "ok"}"
        unlockIconCache[key]?.let { if (!it.isRecycled) return it }

        val boxPx = 116 // 58dp at 2x
        val bitmap = Bitmap.createBitmap(boxPx, boxPx, Bitmap.Config.ARGB_8888).apply {
            density = BITMAP_DENSITY_2X
        }
        val canvas = Canvas(bitmap)

        val iconPx = if (isLarge) 72f else 60f // 36dp or 30dp at 2x
        val scale = iconPx / 24f
        val offset = (boxPx - iconPx) * 0.5f

        val paths = if (isLarge) buildFingerprintPaths(scale, offset) else buildPadlockPaths(scale, offset)
        val strokeWidthPx = 1.8f * scale
        val strokeColor = if (isLow) COLOR_ICON_LOW else COLOR_ICON_DEFAULT

        // Shadow 1: drop-shadow(0 0 10px rgba(0,0,0,.85))
        val glowShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeWidthPx
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = COLOR_SHADOW_GLOW
            maskFilter = BlurMaskFilter(20f, BlurMaskFilter.Blur.NORMAL)
        }
        paths.forEach { canvas.drawPath(it, glowShadowPaint) }

        // Shadow 2: drop-shadow(0 2px 3px rgba(0,0,0,.95))
        val dropShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeWidthPx
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = COLOR_SHADOW_DROP
            maskFilter = BlurMaskFilter(6f, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.save()
        canvas.translate(0f, 4f) // 2dp * 2
        paths.forEach { canvas.drawPath(it, dropShadowPaint) }
        canvas.restore()

        // Crisp foreground stroke without any black border
        val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeWidthPx
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = strokeColor
        }
        paths.forEach { canvas.drawPath(it, fgPaint) }

        unlockIconCache[key] = bitmap
        return bitmap
    }

    /**
     * Renders the 26dp circular monogram badge (`.letter`) used in the header row.
     */
    fun getHeaderLetterBitmap(context: Context, letter: String): Bitmap {
        val clean = letter.trim().take(2)
        headerLetterCache[clean]?.let { if (!it.isRecycled) return it }

        val size = 52 // 26dp at 2x
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            density = BITMAP_DENSITY_2X
        }
        val canvas = Canvas(bitmap)
        val cx = size * 0.5f
        val cy = size * 0.5f
        val r = size * 0.5f - 1f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = COLOR_LETTER_BG
        }
        canvas.drawCircle(cx, cy, r, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f // 1dp at 2x
            color = COLOR_LETTER_BORDER
        }
        canvas.drawCircle(cx, cy, r - 0.5f, borderPaint)

        if (clean.isNotEmpty()) {
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = getBoldTypeface(context)
                textSize = 24f // 12sp at 2x
                textAlign = Paint.Align.CENTER
                color = COLOR_LETTER_TEXT
            }
            val fm = textPaint.fontMetrics
            val baseline = cy - (fm.ascent + fm.descent) * 0.5f
            canvas.drawText(clean, cx, baseline, textPaint)
        }

        headerLetterCache[clean] = bitmap
        return bitmap
    }

    /**
     * Renders the 26dp header avatar badge in priority order:
     *  1. Custom local photo (`customIconPath` + `customIconVersion`),
     *  2. Bundled offline brand vector icon (`brandId`, when not suppressed),
     *  3. Classic obsidian & copper initial letter fallback.
     */
    fun getHeaderAvatarBitmap(context: Context, account: WidgetAccountSummary): Bitmap {
        val customPath = account.customIconPath
        if (!customPath.isNullOrBlank()) {
            val cacheKey = "C|${account.id}|$customPath|${account.customIconVersion}"
            headerAvatarCache[cacheKey]?.let { if (!it.isRecycled) return it }
            val photo = AccountIconBitmapCache.loadOrGet(customPath, account.customIconVersion)
            if (photo != null && !photo.isRecycled) {
                val size = 52 // 26dp at 2x
                val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
                    density = BITMAP_DENSITY_2X
                }
                val canvas = Canvas(bitmap)
                val cx = size * 0.5f
                val cy = size * 0.5f
                val r = size * 0.5f - 1f
                drawCircularCustomPhoto(
                    canvas = canvas,
                    cx = cx,
                    cy = cy,
                    radius = r,
                    photo = photo,
                    borderTopColor = COLOR_AVATAR_BORDER_TOP,
                    borderBottomColor = COLOR_AVATAR_BORDER_BOTTOM,
                    borderStrokeWidth = 1.5f
                )
                if (headerAvatarCache.size >= MAX_AVATAR_CACHE_ENTRIES) headerAvatarCache.clear()
                headerAvatarCache[cacheKey] = bitmap
                return bitmap
            }
        }

        val brand = if (!account.brandIconSuppressed) {
            account.brandId?.let { BrandIconRegistry.findById(it) }
        } else {
            null
        }
        if (brand != null) {
            val cacheKey = "B|${brand.id}"
            headerAvatarCache[cacheKey]?.let { if (!it.isRecycled) return it }
            val size = 52 // 26dp at 2x
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
                density = BITMAP_DENSITY_2X
            }
            val canvas = Canvas(bitmap)
            val cx = size * 0.5f
            val cy = size * 0.5f
            val r = size * 0.5f - 1f
            drawBrandVectorCircle(
                canvas = canvas,
                cx = cx,
                cy = cy,
                radius = r,
                brand = brand,
                isActiveSlot = false,
                rimWidth = 1.5f,
                iconFraction = 0.56f
            )
            if (headerAvatarCache.size >= MAX_AVATAR_CACHE_ENTRIES) headerAvatarCache.clear()
            headerAvatarCache[cacheKey] = bitmap
            return bitmap
        }

        return getHeaderLetterBitmap(context, account.badgeLetter)
    }

    /**
     * Renders one 42dp slot circle (`.av`):
     * - Empty placeholder: 30dp `#2A2420` circle @ 0.42 opacity
     * - Custom photo / Brand vector icon when available, with active/inactive scale & emphasis
     * - Fallback: initial letter + deterministic accent dot (`getSlotDotBitmap`).
     */
    fun getSlotAvatarBitmap(
        context: Context,
        account: WidgetAccountSummary?,
        isActive: Boolean,
        isEmpty: Boolean
    ): Bitmap {
        if (isEmpty || account == null) {
            return getSlotDotBitmap(
                context = context,
                initial = "",
                accentColorArgb = 0,
                isActive = false,
                isEmpty = true
            )
        }

        val box = 84 // 42dp at 2x
        val cx = box * 0.5f
        val cy = box * 0.5f
        val radius = if (isActive) 33.6f else 30f // 16.8dp vs 15dp
        val layerAlpha = if (isActive) 255 else 118 // active full opacity, inactive ~46%

        val customPath = account.customIconPath
        if (!customPath.isNullOrBlank()) {
            val cacheKey = "C|${account.id}|$customPath|${account.customIconVersion}|$isActive"
            slotAvatarCache[cacheKey]?.let { if (!it.isRecycled) return it }
            val photo = AccountIconBitmapCache.loadOrGet(customPath, account.customIconVersion)
            if (photo != null && !photo.isRecycled) {
                val bitmap = Bitmap.createBitmap(box, box, Bitmap.Config.ARGB_8888).apply {
                    density = BITMAP_DENSITY_2X
                }
                val canvas = Canvas(bitmap)
                val saveCount = if (layerAlpha < 255) {
                    @Suppress("DEPRECATION")
                    canvas.saveLayerAlpha(0f, 0f, box.toFloat(), box.toFloat(), layerAlpha)
                } else {
                    -1
                }
                drawCircularCustomPhoto(
                    canvas = canvas,
                    cx = cx,
                    cy = cy,
                    radius = radius,
                    photo = photo,
                    borderTopColor = if (isActive) COLOR_SLOT_ACTIVE_BORDER_TOP else COLOR_AVATAR_BORDER_TOP,
                    borderBottomColor = if (isActive) COLOR_SLOT_ACTIVE_BORDER_BOTTOM else COLOR_AVATAR_BORDER_BOTTOM,
                    borderStrokeWidth = if (isActive) 2.4f else 1.5f
                )
                if (saveCount >= 0) canvas.restoreToCount(saveCount)
                if (slotAvatarCache.size >= MAX_AVATAR_CACHE_ENTRIES) slotAvatarCache.clear()
                slotAvatarCache[cacheKey] = bitmap
                return bitmap
            }
        }

        val brand = if (!account.brandIconSuppressed) {
            account.brandId?.let { BrandIconRegistry.findById(it) }
        } else {
            null
        }
        if (brand != null) {
            val cacheKey = "B|${brand.id}|$isActive"
            slotAvatarCache[cacheKey]?.let { if (!it.isRecycled) return it }
            val bitmap = Bitmap.createBitmap(box, box, Bitmap.Config.ARGB_8888).apply {
                density = BITMAP_DENSITY_2X
            }
            val canvas = Canvas(bitmap)
            val saveCount = if (layerAlpha < 255) {
                @Suppress("DEPRECATION")
                canvas.saveLayerAlpha(0f, 0f, box.toFloat(), box.toFloat(), layerAlpha)
            } else {
                -1
            }
            drawBrandVectorCircle(
                canvas = canvas,
                cx = cx,
                cy = cy,
                radius = radius,
                brand = brand,
                isActiveSlot = isActive,
                rimWidth = if (isActive) 2.4f else 1.5f,
                iconFraction = 0.56f
            )
            if (saveCount >= 0) canvas.restoreToCount(saveCount)
            if (slotAvatarCache.size >= MAX_AVATAR_CACHE_ENTRIES) slotAvatarCache.clear()
            slotAvatarCache[cacheKey] = bitmap
            return bitmap
        }

        return getSlotDotBitmap(
            context = context,
            initial = account.circleInitial,
            accentColorArgb = account.accentColorArgb,
            isActive = isActive,
            isEmpty = false
        )
    }

    /**
     * Renders one 42dp slot circle (`.av`):
     * - Empty placeholder: 30dp `#2A2420` circle @ 0.42 opacity
     * - Inactive account: 30dp accent circle + initial @ 0.42 opacity
     * - Active account: 33.6dp (`30 * 1.12`) accent circle + initial @ 1.0 opacity
     */
    fun getSlotDotBitmap(
        context: Context,
        initial: String,
        accentColorArgb: Int,
        isActive: Boolean,
        isEmpty: Boolean
    ): Bitmap {
        val clean = if (isEmpty) "" else initial.trim().take(2)
        val key = "${clean}_${accentColorArgb}_${isActive}_${isEmpty}"
        slotDotCache[key]?.let { if (!it.isRecycled) return it }

        val box = 84 // 42dp at 2x
        val bitmap = Bitmap.createBitmap(box, box, Bitmap.Config.ARGB_8888).apply {
            density = BITMAP_DENSITY_2X
        }
        val canvas = Canvas(bitmap)
        val cx = box * 0.5f
        val cy = box * 0.5f

        val radius = if (!isEmpty && isActive) 33.6f else 30f // 16.8dp vs 15dp (diameter 33.6dp vs 30dp)
        val layerAlpha = if (!isEmpty && isActive) 255 else 107 // 1.0 vs 0.42

        val saveCount = if (layerAlpha < 255) {
            @Suppress("DEPRECATION")
            canvas.saveLayerAlpha(0f, 0f, box.toFloat(), box.toFloat(), layerAlpha)
        } else {
            -1
        }

        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (isEmpty) COLOR_DOT_EMPTY else accentColorArgb
        }
        canvas.drawCircle(cx, cy, radius, circlePaint)

        if (!isEmpty && clean.isNotEmpty()) {
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = getBoldTypeface(context)
                textSize = if (isActive) 29.12f else 26f // 13px * 1.12 vs 13px at 2x
                textAlign = Paint.Align.CENTER
                color = 0xFFFFFFFF.toInt()
            }
            val fm = textPaint.fontMetrics
            val baseline = cy - (fm.ascent + fm.descent) * 0.5f
            canvas.drawText(clean, cx, baseline, textPaint)
        }

        if (saveCount >= 0) {
            canvas.restoreToCount(saveCount)
        }

        slotDotCache[key] = bitmap
        return bitmap
    }

    private fun drawCircularCustomPhoto(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        photo: Bitmap,
        borderTopColor: Int,
        borderBottomColor: Int,
        borderStrokeWidth: Float
    ) {
        val clipPath = Path().apply { addCircle(cx, cy, radius, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clipPath)

        val backdropPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = COLOR_AVATAR_GRADIENT_TOP
        }
        canvas.drawCircle(cx, cy, radius, backdropPaint)

        val pw = photo.width.toFloat().coerceAtLeast(1f)
        val ph = photo.height.toFloat().coerceAtLeast(1f)
        val diameter = radius * 2f
        val scale = max(diameter / pw, diameter / ph)
        val drawW = pw * scale
        val drawH = ph * scale
        val dst = RectF(
            cx - drawW * 0.5f,
            cy - drawH * 0.5f,
            cx + drawW * 0.5f,
            cy + drawH * 0.5f
        )
        val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(photo, null, dst, photoPaint)
        canvas.restore()

        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = borderStrokeWidth
            shader = LinearGradient(
                cx, cy - radius, cx, cy + radius,
                intArrayOf(borderTopColor, borderBottomColor),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, radius - borderStrokeWidth * 0.5f, rimPaint)
    }

    private fun drawBrandVectorCircle(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        brand: BrandIconSpec,
        isActiveSlot: Boolean,
        rimWidth: Float,
        iconFraction: Float
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = LinearGradient(
                cx, cy - radius, cx, cy + radius,
                intArrayOf(COLOR_AVATAR_GRADIENT_TOP, COLOR_AVATAR_GRADIENT_BOTTOM),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, radius, bgPaint)

        val glowAlpha = if (isActiveSlot) 0.22f else 0.16f
        val glowCenter = withAlphaArgb(brand.brandColorArgb, glowAlpha)
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = RadialGradient(
                cx - radius * 0.5f,
                cy - radius * 0.5f,
                (radius * 1.6f).coerceAtLeast(1f),
                intArrayOf(glowCenter, 0x00000000),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, radius, glowPaint)

        val rimTop = if (isActiveSlot) {
            withAlphaArgb(brand.brandColorArgb, 0.58f)
        } else {
            withAlphaArgb(brand.brandColorArgb, 0.34f)
        }
        val rimBottom = if (isActiveSlot) {
            COLOR_SLOT_ACTIVE_BORDER_BOTTOM
        } else {
            COLOR_AVATAR_BORDER_BOTTOM
        }
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = rimWidth
            shader = LinearGradient(
                cx, cy - radius, cx, cy + radius,
                intArrayOf(rimTop, rimBottom),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, radius - rimWidth * 0.5f, rimPaint)

        val parsedLayers = BrandVectorPathCache.getOrParse(brand)
        val viewport = brand.viewportSize.coerceAtLeast(1f)
        val iconSide = radius * 2f * iconFraction
        val scaleFactor = iconSide / viewport
        val dx = cx - iconSide * 0.5f
        val dy = cy - iconSide * 0.5f

        canvas.save()
        canvas.translate(dx, dy)
        canvas.scale(scaleFactor, scaleFactor)
        for (layer in parsedLayers) {
            val layerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = layer.spec.colorArgb.toInt()
                if (layer.spec.isStroke) {
                    style = Paint.Style.STROKE
                    strokeWidth = layer.spec.strokeWidth
                    strokeCap = if (layer.spec.strokeCapRound) Paint.Cap.ROUND else Paint.Cap.BUTT
                    strokeJoin = Paint.Join.ROUND
                } else {
                    style = Paint.Style.FILL
                }
            }
            canvas.drawPath(layer.path.asAndroidPath(), layerPaint)
        }
        canvas.restore()
    }

    private fun withAlphaArgb(argb: Long, alpha: Float): Int {
        val a = (alpha.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
        return (a shl 24) or (argb.toInt() and 0x00FFFFFF)
    }

    /**
     * Renders the revealed live OTP code directly into a Bitmap using [computeDisplayedProgress]
     * and [computeTimerGlowStops] from `OnyxCodeTimerGlow.kt`, matching `.code` / `.otp` / `.low`
     * CSS rules cleanly across Large (single line 42/46) and Small (stacked 2 lines 25/27).
     */
    fun renderLiveCodeBitmap(
        context: Context,
        rawCode: String,
        digits: Int,
        period: Int,
        isLarge: Boolean,
        nowWallMs: Long,
        nowElapsedMs: Long,
        bornElapsedMs: Long,
        reducedMotion: Boolean
    ): Bitmap {
        val w = if (isLarge) 460 else 282 // 230dp / 141dp at 2x
        val h = if (isLarge) 128 else 200 // 64dp / 100dp at 2x
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            density = BITMAP_DENSITY_2X
        }
        val canvas = Canvas(bitmap)

        val lines = formatCodeLines(rawCode, digits, twoLines = !isLarge)
        val safePeriod = period.coerceAtLeast(1)
        val periodMs = safePeriod * 1000L
        val remMs = periodMs - (nowWallMs % periodMs)
        val ceilSec = ceil(remMs / 1000.0).toInt().coerceIn(1, safePeriod)
        val isLow = ceilSec <= 5

        val rawProgress = (remMs.toFloat() / periodMs.toFloat()).coerceIn(0f, 1f)
        val displayedProgress = computeDisplayedProgress(
            rawProgress = rawProgress,
            elapsedSinceBornMs = (nowElapsedMs - bornElapsedMs).coerceAtLeast(0L),
            remainingSeconds = ceilSec,
            period = safePeriod,
            reducedMotion = reducedMotion
        )
        val stops = computeTimerGlowStops(displayedProgress)

        val hi = if (isLow) COLOR_HI_LOW else COLOR_HI_DEFAULT
        val edge = if (isLow) COLOR_EDGE_LOW else COLOR_EDGE_DEFAULT
        val lo = COLOR_LO_DEFAULT

        // CSS: Large 42px/46px (--bl: 10px), Small 25px/27px (--bl: 6px) at 2x density
        val maxTextWidth = w * 0.92f
        val baseFontSizePx = if (isLarge) 84f else 50f
        val baseLineHeightPx = if (isLarge) 92f else 54f
        val typeface = getBoldTypeface(context)

        val probePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = baseFontSizePx
            letterSpacing = 0.02f
            fontFeatureSettings = "tnum"
        }
        val widestLine = lines.maxOfOrNull { probePaint.measureText(it) } ?: 1f
        val shrink = if (widestLine > maxTextWidth && widestLine > 0f) maxTextWidth / widestLine else 1f
        val fontSizePx = baseFontSizePx * shrink
        val lineHeightPx = baseLineHeightPx * shrink
        val blurRadiusPx = (if (isLarge) 20f else 12f) * shrink

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = fontSizePx
            letterSpacing = 0.02f
            fontFeatureSettings = "tnum"
            textAlign = Paint.Align.CENTER
        }
        val glowPaint = Paint(textPaint).apply {
            alpha = (0.75f * 255f).roundToInt()
            if (blurRadiusPx > 0.5f) {
                maskFilter = BlurMaskFilter(blurRadiusPx, BlurMaskFilter.Blur.NORMAL)
            }
        }

        // Low-time 1s breathe oscillation (1.0 <-> 0.72)
        val breatheAlpha = if (isLow && !reducedMotion) {
            val cyclePos = (nowElapsedMs % 1000L) / 1000f
            val tri = if (cyclePos <= 0.5f) cyclePos * 2f else (1f - cyclePos) * 2f
            // Approximate easeInOut triangle curve
            val eased = tri * tri * (3f - 2f * tri)
            1f - 0.28f * eased
        } else {
            1f
        }

        val saveCount = if (breatheAlpha < 0.999f) {
            @Suppress("DEPRECATION")
            canvas.saveLayerAlpha(
                0f,
                0f,
                w.toFloat(),
                h.toFloat(),
                (breatheAlpha * 255f).roundToInt().coerceIn(0, 255)
            )
        } else {
            -1
        }

        val fm = textPaint.fontMetrics
        val blockHeight = (lines.size - 1) * lineHeightPx
        val centerOffset = -(fm.ascent + fm.descent) * 0.5f
        val firstBaseline = h * 0.5f - blockHeight * 0.5f + centerOffset

        lines.forEachIndexed { idx, line ->
            val measuredW = textPaint.measureText(line).coerceAtLeast(1f)
            val leftX = (w - measuredW) * 0.5f
            val rightX = leftX + measuredW
            val baselineY = firstBaseline + idx * lineHeightPx

            textPaint.shader = if (stops.isSolidLow) {
                LinearGradient(
                    rightX, 0f, leftX, 0f,
                    intArrayOf(lo, lo),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
            } else {
                LinearGradient(
                    rightX, 0f,
                    rightX - measuredW * stops.textSpan, 0f,
                    intArrayOf(hi, hi, edge, lo, lo),
                    stops.textPositions,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawText(line, w * 0.5f, baselineY, textPaint)

            if (stops.hasGlow) {
                val eTransparent = edge and 0x00FFFFFF
                glowPaint.shader = LinearGradient(
                    rightX, 0f,
                    rightX - measuredW * stops.glowSpan, 0f,
                    intArrayOf(eTransparent, eTransparent, edge, eTransparent, eTransparent),
                    stops.glowPositions,
                    Shader.TileMode.CLAMP
                )
                canvas.drawText(line, w * 0.5f, baselineY, glowPaint)
            }
        }

        if (saveCount >= 0) {
            canvas.restoreToCount(saveCount)
        }

        return bitmap
    }

    internal fun formatCodeLines(rawCode: String, digits: Int, twoLines: Boolean): List<String> {
        val clean = rawCode.trim()
        if (clean.isEmpty()) {
            return if (twoLines) listOf("•••", "•••") else listOf("••••••")
        }
        val splitIndex = when {
            digits == 8 || clean.length == 8 -> 4
            clean.length >= 6 -> clean.length / 2
            clean.length == 5 -> 3
            else -> clean.length
        }
        if (splitIndex >= clean.length) return listOf(clean)
        val first = clean.substring(0, splitIndex)
        val second = clean.substring(splitIndex)
        return if (twoLines) listOf(first, second) else listOf("$first $second")
    }

    private fun buildFingerprintPaths(scale: Float, offset: Float): List<Path> {
        fun x(v: Float) = v * scale + offset
        fun y(v: Float) = v * scale + offset

        // Path 1: M12 10 a2 2 0 0 0 -2 2 c0 1 -.1 2.5 -.3 4
        val p1 = Path().apply {
            moveTo(x(12f), y(10f))
            svgArcTo(this, 12f, 10f, 2f, 2f, false, false, 10f, 12f, scale, offset)
            cubicTo(x(10f), y(13f), x(9.9f), y(14.5f), x(9.7f), y(16f))
        }
        // Path 2: M14 13 c0 2.4 0 6.4 -1 9
        val p2 = Path().apply {
            moveTo(x(14f), y(13f))
            cubicTo(x(14f), y(15.4f), x(14f), y(19.4f), x(13f), y(22f))
        }
        // Path 3: M2 12 a10 10 0 0 1 18 -6
        val p3 = Path().apply {
            moveTo(x(2f), y(12f))
            svgArcTo(this, 2f, 12f, 10f, 10f, false, true, 20f, 6f, scale, offset)
        }
        // Path 4: M5 19.5 C5.5 18 6 15 6 12 a6 6 0 0 1 .3 -2
        val p4 = Path().apply {
            moveTo(x(5f), y(19.5f))
            cubicTo(x(5.5f), y(18f), x(6f), y(15f), x(6f), y(12f))
            svgArcTo(this, 6f, 12f, 6f, 6f, false, true, 6.3f, 10f, scale, offset)
        }
        // Path 5: M9 6.8 a6 6 0 0 1 9 5.2 v2
        val p5 = Path().apply {
            moveTo(x(9f), y(6.8f))
            svgArcTo(this, 9f, 6.8f, 6f, 6f, false, true, 18f, 12f, scale, offset)
            lineTo(x(18f), y(14f))
        }
        return listOf(p1, p2, p3, p4, p5)
    }

    private fun buildPadlockPaths(scale: Float, offset: Float): List<Path> {
        fun x(v: Float) = v * scale + offset
        fun y(v: Float) = v * scale + offset

        // <rect x="4" y="11" width="16" height="10" rx="2"/>
        val body = Path().apply {
            addRoundRect(
                RectF(x(4f), y(11f), x(20f), y(21f)),
                2f * scale,
                2f * scale,
                Path.Direction.CW
            )
        }
        // <path d="M8 11V7a4 4 0 0 1 8 0v4"/>
        val shackle = Path().apply {
            moveTo(x(8f), y(11f))
            lineTo(x(8f), y(7f))
            svgArcTo(this, 8f, 7f, 4f, 4f, false, true, 16f, 7f, scale, offset)
            lineTo(x(16f), y(11f))
        }
        return listOf(body, shackle)
    }

    /**
     * Exact SVG circular/elliptical arc conversion (W3C SVG 1.1 F.6.5 / F.6.6) with xAxisRotation=0.
     */
    private fun svgArcTo(
        path: Path,
        x0: Float,
        y0: Float,
        rxIn: Float,
        ryIn: Float,
        largeArcFlag: Boolean,
        sweepFlag: Boolean,
        x: Float,
        y: Float,
        scale: Float,
        offset: Float
    ) {
        if (x0 == x && y0 == y) return
        val dx2 = (x0 - x) * 0.5
        val dy2 = (y0 - y) * 0.5
        var rx = abs(rxIn.toDouble())
        var ry = abs(ryIn.toDouble())
        if (rx == 0.0 || ry == 0.0) {
            path.lineTo(x * scale + offset, y * scale + offset)
            return
        }
        val radiiCheck = (dx2 * dx2) / (rx * rx) + (dy2 * dy2) / (ry * ry)
        if (radiiCheck > 1.0) {
            val s = sqrt(radiiCheck)
            rx *= s
            ry *= s
        }
        val sign = if (largeArcFlag == sweepFlag) -1.0 else 1.0
        val rxSq = rx * rx
        val rySq = ry * ry
        val x1pSq = dx2 * dx2
        val y1pSq = dy2 * dy2
        val num = max(0.0, rxSq * rySq - rxSq * y1pSq - rySq * x1pSq)
        val den = rxSq * y1pSq + rySq * x1pSq
        val coef = sign * sqrt(if (den == 0.0) 0.0 else num / den)
        val cxp = coef * (rx * dy2 / ry)
        val cyp = coef * -(ry * dx2 / rx)

        val cx = cxp + (x0 + x) * 0.5
        val cy = cyp + (y0 + y) * 0.5

        fun vecAngle(ux: Double, uy: Double, vx: Double, vy: Double): Double {
            val dot = ux * vx + uy * vy
            val len = sqrt((ux * ux + uy * uy) * (vx * vx + vy * vy)).coerceAtLeast(1e-9)
            val ratio = (dot / len).coerceIn(-1.0, 1.0)
            var ang = acos(ratio)
            if (ux * vy - uy * vx < 0) ang = -ang
            return ang * 180.0 / PI
        }

        val ux = (dx2 - cxp) / rx
        val uy = (dy2 - cyp) / ry
        val vx = (-dx2 - cxp) / rx
        val vy = (-dy2 - cyp) / ry

        val startDeg = vecAngle(1.0, 0.0, ux, uy)
        var sweepDeg = vecAngle(ux, uy, vx, vy)
        if (!sweepFlag && sweepDeg > 0) sweepDeg -= 360.0
        if (sweepFlag && sweepDeg < 0) sweepDeg += 360.0

        val oval = RectF(
            ((cx - rx) * scale + offset).toFloat(),
            ((cy - ry) * scale + offset).toFloat(),
            ((cx + rx) * scale + offset).toFloat(),
            ((cy + ry) * scale + offset).toFloat()
        )
        path.arcTo(oval, startDeg.toFloat(), sweepDeg.toFloat(), false)
    }
}
