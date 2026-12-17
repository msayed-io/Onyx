package com.example.ui.components

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.AppleContinuousRoundedShape
import com.example.ui.theme.Label
import com.example.ui.theme.OnyxAccent
import com.example.ui.theme.OpaqueSeparator
import com.example.ui.theme.SecondarySystemBackground
import com.example.ui.theme.Separator
import com.example.ui.theme.SystemBackground
import com.example.ui.theme.SystemGray
import com.example.ui.theme.SystemRed
import com.example.ui.theme.ThmanyahSansFamily
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Reusable Onyx floating context dropdown overlay matching [PinFoldersMenuOverlay]'s exact
 * design tokens, Haze frosted blur (API 31+), obsidian gradient fallback, spring-pop easing,
 * dim scrim, optional lifted anchor highlight, lifecycle auto-dismiss, and BackHandler.
 */
@Composable
internal fun OnyxDropdownMenuOverlay(
    visible: Boolean,
    anchorBoundsInRoot: Rect,
    groups: List<List<MenuItemSpec>>,
    hazeState: HazeState?,
    onDismiss: () -> Unit,
    menuWidthDp: Dp = 216.dp,
    scrimTestTag: String = "onyx_dropdown_scrim",
    menuTestTag: String = "onyx_dropdown_menu",
    liftedAnchorContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    var rendered by remember { mutableStateOf(visible) }
    val scaleAnim = remember { Animatable(0.4f) }
    val menuAlphaAnim = remember { Animatable(0f) }
    val scrimAlphaAnim = remember { Animatable(0f) }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, visible) {
        if (!visible) return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                onDismiss()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = visible) {
        onDismiss()
    }

    LaunchedEffect(visible) {
        if (visible) {
            rendered = true
            menuSize = IntSize.Zero
            scaleAnim.snapTo(0.4f)
            menuAlphaAnim.snapTo(0f)
            scrimAlphaAnim.snapTo(0f)
            launch {
                scrimAlphaAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(effectiveDuration(PinFoldersMotionTokens.SCRIM_DIM_MS, reducedMotion))
                )
            }
            launch {
                menuAlphaAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(effectiveDuration(PinFoldersMotionTokens.MENU_OPEN_ALPHA_MS, reducedMotion))
                )
            }
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = effectiveDuration(PinFoldersMotionTokens.MENU_OPEN_SCALE_MS, reducedMotion),
                    easing = effectiveEasing(PinFoldersMotionTokens.MenuPopEasing, reducedMotion)
                )
            )
        } else if (rendered) {
            val closeMs = effectiveDuration(PinFoldersMotionTokens.MENU_CLOSE_MS, reducedMotion)
            launch { scrimAlphaAnim.animateTo(0f, tween(closeMs)) }
            launch { menuAlphaAnim.animateTo(0f, tween(closeMs)) }
            scaleAnim.animateTo(0.4f, tween(closeMs))
            rendered = false
            menuSize = IntSize.Zero
        }
    }

    if (!rendered || anchorBoundsInRoot == Rect.Zero) return

    val parentLayoutDir = LocalLayoutDirection.current
    val density = LocalDensity.current
    val isClosing = !visible

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .zIndex(25f)
        ) {
            val containerW = constraints.maxWidth.toFloat()
            val containerH = constraints.maxHeight.toFloat()

            val useBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && hazeState != null
            val scrimColor = SystemBackground.copy(alpha = if (useBlur) 0.48f else 0.70f)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = scrimAlphaAnim.value }
                    .background(scrimColor)
                    .then(
                        if (useBlur) {
                            Modifier.hazeEffect(
                                state = hazeState,
                                style = HazeStyle(
                                    backgroundColor = SystemBackground.copy(alpha = 0.42f),
                                    tint = HazeTint(SystemBackground.copy(alpha = 0.36f)),
                                    blurRadius = 6.dp
                                )
                            )
                        } else {
                            Modifier
                        }
                    )
                    .then(
                        if (!isClosing) {
                            Modifier.pointerInput(Unit) {
                                detectTapGestures { onDismiss() }
                            }
                        } else {
                            Modifier
                        }
                    )
                    .testTag(scrimTestTag)
            )

            if (liftedAnchorContent != null) {
                val liftFraction = scrimAlphaAnim.value.coerceIn(0f, 1f)
                val currentScale = 1f + 0.06f * liftFraction
                CompositionLocalProvider(LocalLayoutDirection provides parentLayoutDir) {
                    Box(
                        modifier = Modifier
                            .zIndex(30f)
                            .absoluteOffset {
                                IntOffset(
                                    anchorBoundsInRoot.left.roundToInt(),
                                    anchorBoundsInRoot.top.roundToInt()
                                )
                            }
                            .width(with(density) { anchorBoundsInRoot.width.toDp() })
                            .height(with(density) { anchorBoundsInRoot.height.toDp() })
                            .graphicsLayer {
                                scaleX = currentScale
                                scaleY = currentScale
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        liftedAnchorContent()
                    }
                }
            }

            val effectiveMenuWidthPx = with(density) { menuWidthDp.toPx() }
                .coerceAtMost((containerW - with(density) { 32.dp.toPx() }).coerceAtLeast(160f))
            val effectiveMenuWidthDp = with(density) { effectiveMenuWidthPx.toDp() }

            val pos = computeMenuPosition(
                containerWidthPx = containerW,
                containerHeightPx = containerH,
                menuWidthPx = effectiveMenuWidthPx,
                menuHeightPx = menuSize.height.toFloat(),
                anchorRect = anchorBoundsInRoot,
                pressXInRoot = (anchorBoundsInRoot.left + anchorBoundsInRoot.right) * 0.5f,
                edgePaddingPx = with(density) { 16.dp.toPx() },
                anchorGapPx = with(density) { 10.dp.toPx() },
                flipSafetyPx = with(density) { 14.dp.toPx() }
            )

            val menuShape = AppleContinuousRoundedShape(18.dp)
            val maxMenuHeightDp = with(density) { (containerH * 0.50f).toDp() }
            val menuGradient = Brush.verticalGradient(
                colors = listOf(SecondarySystemBackground, Color(0xFF170F0C))
            )
            val blurTintColor = SecondarySystemBackground.copy(alpha = 0.90f)

            CompositionLocalProvider(LocalLayoutDirection provides parentLayoutDir) {
                Column(
                    modifier = Modifier
                        .zIndex(40f)
                        .absoluteOffset { IntOffset(pos.xPx.roundToInt(), pos.yPx.roundToInt()) }
                        .width(effectiveMenuWidthDp)
                        .heightIn(max = maxMenuHeightDp)
                        .onSizeChanged { menuSize = it }
                        .graphicsLayer {
                            val s = if (menuSize.height == 0) 0.4f else scaleAnim.value
                            scaleX = s
                            scaleY = s
                            alpha = if (menuSize.height == 0) 0f else menuAlphaAnim.value
                            transformOrigin = TransformOrigin(pos.originX, pos.originY)
                        }
                        .shadow(
                            elevation = 22.dp,
                            shape = menuShape,
                            ambientColor = Color.Black.copy(alpha = 0.58f),
                            spotColor = Color.Black.copy(alpha = 0.58f)
                        )
                        .clip(menuShape)
                        .then(
                            if (useBlur) {
                                Modifier
                                    .background(SecondarySystemBackground.copy(alpha = 0.88f))
                                    .hazeEffect(
                                        state = hazeState,
                                        style = HazeStyle(
                                            backgroundColor = blurTintColor,
                                            tint = HazeTint(blurTintColor),
                                            blurRadius = 36.dp
                                        )
                                    )
                            } else {
                                Modifier.background(menuGradient)
                            }
                        )
                        .border(0.75.dp, OpaqueSeparator, menuShape)
                        .testTag(menuTestTag)
                        .padding(5.dp)
                        .verticalScroll(rememberScrollState())
                        .semantics { }
                ) {
                    groups.forEachIndexed { groupIdx, groupItems ->
                        if (groupIdx > 0) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = Separator,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                        groupItems.forEach { item ->
                            val itemShape = AppleContinuousRoundedShape(12.dp)
                            val textColor = if (item.destructive) SystemRed else Label
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                                    .clip(itemShape)
                                    .clickable(
                                        enabled = !isClosing,
                                        role = Role.Button,
                                        onClick = {
                                            item.onClick()
                                            if (!item.keepsMenuOpenForSubmenu) {
                                                onDismiss()
                                            }
                                        }
                                    )
                                    .padding(horizontal = 10.dp)
                                    .then(if (item.testTag != null) Modifier.testTag(item.testTag) else Modifier),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (item.checked != null) {
                                    Box(
                                        modifier = Modifier.width(16.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (item.checked) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_pf_check),
                                                contentDescription = null,
                                                tint = OnyxAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                }

                                Text(
                                    text = item.title,
                                    fontFamily = ThmanyahSansFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = textColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )

                                if (item.count != null) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = item.count.toString(),
                                        fontFamily = ThmanyahSansFamily,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 12.sp,
                                        color = SystemGray
                                    )
                                }

                                if (item.iconRes != null) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        painter = painterResource(item.iconRes),
                                        contentDescription = null,
                                        tint = textColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else if (item.imageVector != null) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = item.imageVector,
                                        contentDescription = null,
                                        tint = textColor,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
