package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.brandicons.BrandIconRegistry
import com.example.brandicons.BrandIconSpec
import com.example.brandicons.BrandVectorPathCache
import com.example.data.AccountIconBitmapCache
import com.example.model.OnyxAccount
import com.example.ui.theme.CardBorderBottom
import com.example.ui.theme.CardBorderTop
import com.example.ui.theme.Label
import com.example.ui.theme.TertiarySystemBackground
import com.example.ui.theme.ThmanyahSerifDisplayFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Unified account circular avatar rendered across Onyx screens:
 *  1. Custom user-picked local photo (if set and readable), with flicker-free LRU bitmap cache.
 *  2. Bundled offline vector brand icon (when matched automatically and not suppressed).
 *  3. Classic obsidian & copper initial letter fallback ([OnyxAccount.badgeLetter]).
 */
@Composable
fun AccountAvatar(
    account: OnyxAccount,
    size: Dp = 40.dp,
    badgeFontSize: TextUnit = 16.sp,
    testTagPrefix: String? = null,
    modifier: Modifier = Modifier
) {
    val iconPath = account.customIconPath
    val iconVersion = account.customIconVersion
    val syncBitmap = remember(iconPath, iconVersion) {
        AccountIconBitmapCache.getCached(iconPath, iconVersion)
    }
    val loadedBitmap by produceState<Bitmap?>(
        initialValue = syncBitmap,
        key1 = iconPath,
        key2 = iconVersion
    ) {
        if (iconPath.isNullOrBlank()) {
            value = null
        } else if (syncBitmap != null) {
            value = syncBitmap
        } else {
            value = withContext(Dispatchers.IO) {
                AccountIconBitmapCache.loadOrGet(iconPath, iconVersion)
            }
        }
    }

    val effectiveCustomBitmap = syncBitmap ?: loadedBitmap
    val matchedBrand = remember(account.issuer, account.accountName) {
        BrandIconRegistry.match(account)
    }

    when {
        effectiveCustomBitmap != null && !effectiveCustomBitmap.isRecycled -> {
            CustomPhotoAvatar(
                bitmap = effectiveCustomBitmap,
                contentDescription = account.displayTitle.ifBlank { account.accountName },
                size = size,
                testTag = testTagPrefix?.let { "${it}_custom" },
                modifier = modifier
            )
        }
        matchedBrand != null && !account.brandIconSuppressed -> {
            BrandVectorAvatar(
                brand = matchedBrand,
                size = size,
                testTag = testTagPrefix?.let { "${it}_brand_${matchedBrand.id}" },
                modifier = modifier
            )
        }
        else -> {
            InitialLetterAvatar(
                letter = account.badgeLetter,
                size = size,
                fontSize = badgeFontSize,
                testTag = testTagPrefix?.let { "${it}_letter" },
                modifier = modifier
            )
        }
    }
}

@Composable
private fun CustomPhotoAvatar(
    bitmap: Bitmap,
    contentDescription: String,
    size: Dp,
    testTag: String?,
    modifier: Modifier = Modifier
) {
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(TertiarySystemBackground, CircleShape)
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(colors = listOf(CardBorderTop, CardBorderBottom)),
                shape = CircleShape
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Image(
            bitmap = imageBitmap,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            filterQuality = FilterQuality.High,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun BrandVectorAvatar(
    brand: BrandIconSpec,
    size: Dp,
    testTag: String?,
    modifier: Modifier = Modifier
) {
    val parsedLayers = remember(brand.id) { BrandVectorPathCache.getOrParse(brand) }
    val tintColor = brand.brandColor
    val topGlow = tintColor.copy(alpha = 0.16f)
    val rimTop = tintColor.copy(alpha = 0.34f)
    val innerPadding = size * 0.22f

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(TertiarySystemBackground, Color(0xFF201410))
                ),
                shape = CircleShape
            )
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(topGlow, Color.Transparent),
                    center = Offset.Zero,
                    radius = Float.POSITIVE_INFINITY
                ),
                shape = CircleShape
            )
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(colors = listOf(rimTop, CardBorderBottom)),
                shape = CircleShape
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val side = minOf(this.size.width, this.size.height)
            if (side <= 0f || brand.viewportSize <= 0f) return@Canvas
            val scaleFactor = side / brand.viewportSize
            val dx = (this.size.width - side) * 0.5f
            val dy = (this.size.height - side) * 0.5f

            withTransform({
                translate(left = dx, top = dy)
                scale(scaleX = scaleFactor, scaleY = scaleFactor, pivot = Offset.Zero)
            }) {
                for (layer in parsedLayers) {
                    val color = Color(layer.spec.colorArgb)
                    if (layer.spec.isStroke) {
                        drawPath(
                            path = layer.path,
                            color = color,
                            style = Stroke(
                                width = layer.spec.strokeWidth,
                                cap = if (layer.spec.strokeCapRound) StrokeCap.Round else StrokeCap.Butt,
                                join = StrokeJoin.Round
                            )
                        )
                    } else {
                        drawPath(
                            path = layer.path,
                            color = color,
                            style = Fill
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InitialLetterAvatar(
    letter: String,
    size: Dp,
    fontSize: TextUnit,
    testTag: String?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .onyxCardSurface(shape = CircleShape, elevated = true)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = letter,
            fontFamily = ThmanyahSerifDisplayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            color = Label
        )
    }
}
