package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import com.example.R
import com.example.model.OnyxAccount
import com.example.ui.theme.AppleContinuousRoundedShape
import com.example.ui.theme.Label
import com.example.ui.theme.OnyxAccent
import com.example.ui.theme.OnyxAccentBright
import com.example.ui.theme.SecondaryLabel
import com.example.ui.theme.TertiarySystemBackground
import com.example.ui.theme.ThmanyahSansFamily
import com.example.ui.theme.ThmanyahSerifDisplayFamily
import com.example.ui.theme.ThmanyahSerifTextFamily

/**
 * Lean account row: badge · issuer (+ optional pin) · code · countdown (or HOTP counter + next button / reorder grip).
 *  - single tap  -> copy (haptic + caller shows the toast)
 *  - double tap  -> open details
 *  - long press  -> opens Pin & Folders context menu (disabled in reorder mode)
 */
@Composable
fun AccountCodeCard(
    account: OnyxAccount,
    formattedCode: String,
    remainingSeconds: Int,
    isCopied: Boolean,
    onCopy: () -> Unit,
    onOpenDetails: () -> Unit,
    onIncrementCounter: (() -> Unit)? = null,
    isPinned: Boolean = false,
    isReorderMode: Boolean = false,
    isDragging: Boolean = false,
    onLongPress: ((rowBoundsInRoot: Rect, pressOffsetInRoot: Offset) -> Unit)? = null,
    dragHandleModifier: Modifier = Modifier,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val pressScale by animateFloatAsState(
        targetValue = when {
            isDragging -> 1.02f
            isCopied -> 0.985f
            else -> 1f
        },
        animationSpec = tween(effectiveDuration(120, reducedMotion)),
        label = "card_press"
    )

    var rowBounds by remember { mutableStateOf(Rect.Zero) }
    val latestOnCopy by rememberUpdatedState(onCopy)
    val latestOnOpenDetails by rememberUpdatedState(onOpenDetails)
    val latestOnLongPress by rememberUpdatedState(onLongPress)
    val moreActionsLabel = stringResource(R.string.pf_a11y_more_actions)

    val cardShape = if (isDragging) AppleContinuousRoundedShape(20.dp) else RoundedCornerShape(0.dp)

    Row(
        modifier = modifier
            .testTag("account_item_${account.id}")
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                rowBounds = coords.boundsInRoot()
            }
            .scale(pressScale)
            .then(
                if (isDragging) {
                    Modifier
                        .shadow(18.dp, cardShape, ambientColor = Color.Black.copy(0.55f), spotColor = Color.Black.copy(0.55f))
                        .clip(cardShape)
                        .background(TertiarySystemBackground)
                } else {
                    Modifier
                }
            )
            .then(
                if (!isReorderMode && latestOnLongPress != null) {
                    Modifier.semantics {
                        customActions = listOf(
                            CustomAccessibilityAction(label = moreActionsLabel) {
                                latestOnLongPress?.invoke(rowBounds, rowBounds.center)
                                true
                            }
                        )
                    }
                } else {
                    Modifier
                }
            )
            .then(
                if (!isReorderMode) {
                    Modifier.pointerInput(account.id, latestOnLongPress != null) {
                        detectTapGestures(
                            onTap = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                latestOnCopy()
                            },
                            onDoubleTap = { latestOnOpenDetails() },
                            onLongPress = if (latestOnLongPress != null) {
                                { localOffset ->
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    val rootPoint = Offset(
                                        x = rowBounds.left + localOffset.x,
                                        y = rowBounds.top + localOffset.y
                                    )
                                    latestOnLongPress?.invoke(rowBounds, rootPoint)
                                }
                            } else null
                        )
                    }
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .onyxCardSurface(shape = CircleShape, elevated = true),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = account.badgeLetter,
                    fontFamily = ThmanyahSerifDisplayFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Label
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = account.issuer,
                        fontFamily = ThmanyahSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = Label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(textDirection = TextDirection.ContentOrLtr),
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isPinned) {
                        Spacer(modifier = Modifier.width(7.dp))
                        Icon(
                            painter = painterResource(R.drawable.ic_pf_pin),
                            contentDescription = null,
                            tint = OnyxAccentBright,
                            modifier = Modifier
                                .size(13.dp)
                                .testTag("account_pin_icon_${account.id}")
                        )
                    }
                }
                if (account.isHotp) {
                    Text(
                        text = "${stringResource(R.string.type_hotp)} · #${account.counter}",
                        fontFamily = ThmanyahSerifTextFamily,
                        fontSize = 11.sp,
                        color = SecondaryLabel,
                        maxLines = 1
                    )
                } else if (account.isSteam) {
                    Text(
                        text = stringResource(R.string.type_steam),
                        fontFamily = ThmanyahSerifTextFamily,
                        fontSize = 11.sp,
                        color = SecondaryLabel,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        if (isReorderMode) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = formattedCode,
                        fontFamily = ThmanyahSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        letterSpacing = 1.sp,
                        color = SecondaryLabel,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                val gripCd = stringResource(R.string.pf_drag_to_reorder_cd)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .then(dragHandleModifier)
                        .semantics { contentDescription = gripCd }
                        .testTag("reorder_grip_${account.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_pf_grip),
                        contentDescription = gripCd,
                        tint = SecondaryLabel,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else if (account.isHotp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = formattedCode,
                        fontFamily = ThmanyahSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        letterSpacing = 1.sp,
                        color = Label,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
                if (onIncrementCounter != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(TertiarySystemBackground)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onIncrementCounter()
                            }
                            .testTag("hotp_next_button_${account.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.cd_hotp_next),
                            tint = OnyxAccent,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        } else {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OnyxCodeTimerGlow(
                    accountKey = account.id,
                    formattedCode = formattedCode,
                    remainingSeconds = remainingSeconds,
                    period = account.effectivePeriod,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

/**
 * Minimal confirmation pill with plain text sliding up from the bottom.
 */
@Composable
fun CopiedToast(
    visible: Boolean,
    text: String? = null,
    modifier: Modifier = Modifier
) {
    val label = text ?: stringResource(R.string.copied_toast)
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(160)) + slideInVertically(tween(200)) { it / 2 },
        exit = fadeOut(tween(200)) + slideOutVertically(tween(220)) { it / 2 },
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(bottom = 92.dp)
                .shadow(14.dp, CircleShape, ambientColor = Color.Black.copy(0.45f))
                .onyxCardSurface(shape = CircleShape, elevated = true)
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                fontFamily = ThmanyahSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = Label
            )
        }
    }
}
