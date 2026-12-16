package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CardBorderBottom
import com.example.ui.theme.CardBorderTop
import com.example.ui.theme.Label
import com.example.ui.theme.OnOnyxAccent
import com.example.ui.theme.OnyxAccent
import com.example.ui.theme.OnyxAccentBright
import com.example.ui.theme.OnyxShapes
import com.example.ui.theme.SecondaryLabel
import com.example.ui.theme.SecondarySystemBackground
import com.example.ui.theme.ThmanyahSansFamily
import com.example.ui.theme.ThmanyahSerifDisplayFamily
import kotlinx.coroutines.delay

/**
 * Compact MainScreen floating header:
 * - Leading: Onyx's existing brand capsule ("Onyx"), smoothly collapsing when search opens.
 * - Trailing: Compact 46dp pill containing Filter/Done morph button + inline search + Search/X button.
 */
@Composable
fun PinFoldersHeaderCapsule(
    hasActiveFilter: Boolean,
    isCategoryMenuOpen: Boolean,
    isReorderMode: Boolean,
    isSearchOpen: Boolean,
    searchQuery: String,
    onFilterOrDoneClick: () -> Unit,
    onFilterButtonBoundsChanged: (Rect) -> Unit,
    onSearchToggleClick: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(isSearchOpen) {
        if (isSearchOpen) {
            if (!reducedMotion) delay(180)
            runCatching { focusRequester.requestFocus() }
        } else {
            focusManager.clearFocus(force = true)
        }
    }

    val topSafeInsets = WindowInsets.statusBars
        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)

    val brandVisible = !isSearchOpen
    val capsuleShape = RoundedCornerShape(23.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(topSafeInsets)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Onyx leading brand capsule (collapses cleanly when inline search expands)
        AnimatedVisibility(
            visible = brandVisible,
            enter = expandHorizontally(
                animationSpec = tween(
                    durationMillis = effectiveDuration(PinFoldersMotionTokens.CAPSULE_EXPAND_MS, reducedMotion),
                    easing = effectiveEasing(PinFoldersMotionTokens.CapsuleExpandEasing, reducedMotion)
                )
            ) + fadeIn(tween(effectiveDuration(200, reducedMotion))),
            exit = shrinkHorizontally(
                animationSpec = tween(
                    durationMillis = effectiveDuration(PinFoldersMotionTokens.CAPSULE_EXPAND_MS, reducedMotion),
                    easing = effectiveEasing(PinFoldersMotionTokens.CapsuleExpandEasing, reducedMotion)
                )
            ) + fadeOut(tween(effectiveDuration(160, reducedMotion)))
        ) {
            Box(
                modifier = Modifier
                    .height(46.dp)
                    .shadow(
                        elevation = 18.dp,
                        shape = OnyxShapes.Capsule,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.45f),
                        spotColor = Color.Black.copy(alpha = 0.55f)
                    )
                    .shadow(
                        elevation = 2.dp,
                        shape = OnyxShapes.Capsule,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.56f),
                        spotColor = Color.Black.copy(alpha = 0.62f)
                    )
                    .onyxCardSurface(shape = OnyxShapes.Capsule, elevated = false)
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    fontFamily = ThmanyahSerifDisplayFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Label,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        if (brandVisible) {
            Spacer(modifier = Modifier.width(12.dp))
        }

        // Compact capsule: Filter / Done + inline search + Search / X
        val capsuleSurface = SecondarySystemBackground.copy(alpha = 0.94f)
        Row(
            modifier = Modifier
                .then(if (isSearchOpen) Modifier.weight(1f) else Modifier)
                .height(46.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = capsuleShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.45f),
                    spotColor = Color.Black.copy(alpha = 0.55f)
                )
                .shadow(
                    elevation = 2.dp,
                    shape = capsuleShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.56f),
                    spotColor = Color.Black.copy(alpha = 0.62f)
                )
                .clip(capsuleShape)
                .background(capsuleSurface)
                .border(
                    width = 0.75.dp,
                    brush = Brush.verticalGradient(listOf(CardBorderTop, CardBorderBottom)),
                    shape = capsuleShape
                )
                .padding(horizontal = 2.dp)
                .testTag("pf_compact_capsule"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1) Filter / Done morph button (shrinks to 0 width when search opens)
            val filterWidth by animateDpAsState(
                targetValue = if (isSearchOpen) 0.dp else 44.dp,
                animationSpec = tween(
                    durationMillis = effectiveDuration(PinFoldersMotionTokens.FILTER_SHRINK_MS, reducedMotion),
                    easing = effectiveEasing(PinFoldersMotionTokens.CapsuleExpandEasing, reducedMotion)
                ),
                label = "filter_width"
            )
            val filterSlotAlpha by animateFloatAsState(
                targetValue = if (isSearchOpen) 0f else 1f,
                animationSpec = tween(effectiveDuration(200, reducedMotion)),
                label = "filter_slot_alpha"
            )

            val doneFraction by animateFloatAsState(
                targetValue = if (isReorderMode) 1f else 0f,
                animationSpec = tween(
                    durationMillis = effectiveDuration(PinFoldersMotionTokens.DONE_MORPH_MS, reducedMotion),
                    easing = effectiveEasing(PinFoldersMotionTokens.DoneMorphEasing, reducedMotion)
                ),
                label = "done_morph"
            )
            val doneAlpha by animateFloatAsState(
                targetValue = if (isReorderMode) 1f else 0f,
                animationSpec = tween(effectiveDuration(200, reducedMotion)),
                label = "done_alpha"
            )
            val filterIconAlpha by animateFloatAsState(
                targetValue = if (isReorderMode) 0f else 1f,
                animationSpec = tween(effectiveDuration(200, reducedMotion)),
                label = "filter_icon_alpha"
            )

            val categoriesCd = stringResource(R.string.pf_categories_cd)
            val doneCd = stringResource(R.string.pf_done_cd)
            val filterRoleCd = if (isReorderMode) doneCd else categoriesCd

            if (filterWidth > 0.5.dp) {
                Box(
                    modifier = Modifier
                        .then(if (!isSearchOpen) Modifier.minimumInteractiveComponentSize() else Modifier)
                        .width(filterWidth)
                        .fillMaxHeight()
                        .alpha(filterSlotAlpha)
                        .onGloballyPositioned { coords ->
                            onFilterButtonBoundsChanged(coords.boundsInRoot())
                        }
                        .clip(CircleShape)
                        .semantics { contentDescription = filterRoleCd }
                        .clickable(
                            enabled = !isSearchOpen,
                            role = Role.Button,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onFilterOrDoneClick
                        )
                        .testTag("pf_filter_button"),
                    contentAlignment = Alignment.Center
                ) {
                    // Filter lines icon (rotates +70deg and scales down to 0.4f on reorder)
                    val filterTint = if (isCategoryMenuOpen || hasActiveFilter) OnyxAccentBright else Label
                    Icon(
                        painter = painterResource(R.drawable.ic_pf_filter),
                        contentDescription = null,
                        tint = filterTint,
                        modifier = Modifier
                            .size(21.dp)
                            .graphicsLayer {
                                val f = doneFraction.coerceIn(0f, 1.3f)
                                val scale = (1f - 0.6f * f).coerceIn(0.4f, 1f)
                                scaleX = scale
                                scaleY = scale
                                rotationZ = 70f * f
                                alpha = filterIconAlpha
                            }
                    )

                    // Active filter dot (hidden in reorder mode)
                    if (hasActiveFilter && !isReorderMode) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 9.dp, end = 9.dp)
                                .size(11.dp)
                                .testTag("pf_active_filter_dot")
                                .background(SecondarySystemBackground, CircleShape)
                                .padding(2.dp)
                                .background(OnyxAccent, CircleShape)
                        )
                    }

                    // Orange circle Done button (rotates from -70deg -> 0deg, scale 0.4 -> 1.0)
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .graphicsLayer {
                                val scale = (0.4f + 0.6f * doneFraction).coerceAtLeast(0.4f)
                                scaleX = scale
                                scaleY = scale
                                rotationZ = -70f * (1f - doneFraction)
                                alpha = doneAlpha
                            }
                            .clip(CircleShape)
                            .background(OnyxAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_pf_check_done),
                            contentDescription = null,
                            tint = OnOnyxAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // 2) Inline search text field when search is open
            if (isSearchOpen) {
                val inputAlpha by animateFloatAsState(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = effectiveDuration(250, reducedMotion),
                        delayMillis = effectiveDuration(100, reducedMotion)
                    ),
                    label = "search_input_alpha"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(start = 18.dp, end = 4.dp)
                        .alpha(inputAlpha),
                    contentAlignment = Alignment.CenterStart
                ) {
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = ThmanyahSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp,
                            color = Label
                        ),
                        cursorBrush = SolidColor(OnyxAccent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { focusManager.clearFocus() }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .testTag("pf_inline_search_input"),
                        decorationBox = { innerTextField ->
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.pf_search_placeholder),
                                    fontFamily = ThmanyahSansFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.sp,
                                    color = SecondaryLabel,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            innerTextField()
                        }
                    )
                }
            }

            // 3) Search / Close button
            val searchCd = if (isSearchOpen) {
                stringResource(R.string.cd_clear_search)
            } else {
                stringResource(R.string.pf_search_cd)
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .widthIn(min = 44.dp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClick = onSearchToggleClick
                    )
                    .testTag("pf_search_toggle_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(
                        if (isSearchOpen) R.drawable.ic_pf_x else R.drawable.ic_pf_search
                    ),
                    contentDescription = searchCd,
                    tint = Label,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}
