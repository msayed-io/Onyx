package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Renders the pure 100%-transparent Onyx brand mark at an exact 1:1 aspect ratio
 * using ContentScale.Fit with zero tint, ColorFilter, shadow, or border alterations.
 */
@Composable
fun OnyxEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    contentDescription: String? = null
) {
    Image(
        painter = painterResource(id = R.drawable.onyx_logo_transparent),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(size)
            .aspectRatio(1f)
    )
}

/**
 * Hero presentation of the transparent Onyx brand logo
 * for LockScreen, WelcomeScreen, TotpExplanationScreen, and EmptyStateScreen.
 */
@Composable
fun OnyxHeroLogo(
    size: Dp = 112.dp,
    modifier: Modifier = Modifier
) {
    OnyxEmblem(
        size = size,
        contentDescription = stringResource(R.string.cd_brand_logo),
        modifier = modifier
    )
}
