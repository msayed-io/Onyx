package com.example.widget

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.crypto.TotpGenerator
import com.example.model.OnyxAccount
import com.example.ui.components.computeDisplayedProgress
import com.example.ui.components.computeTimerGlowStops
import com.example.ui.theme.ThmanyahSansFamily
import com.example.ui.theme.ThmanyahSerifTextFamily
import kotlinx.coroutines.delay
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val REVEAL_TIMEOUT_MS = 30_000L
private const val COPY_FEEDBACK_MS = 1_500L
private const val BLUR_TO_FONT_RATIO = 0.24f

private val RevealRimColors = listOf(
    Color(0x57FFFFFF),
    Color(0x0DFFFFFF),
    Color(0x52FF8A3D)
)
private val RevealObsidian = Color(0xFF100B09)
private val RevealCopperWash = Color(0x38FF6E14)
private val RevealTextPrimary = Color(0xFFF6EDE4)
private val RevealTextSecondary = Color(0xFFA89888)
private val RevealFooterCopper = Color(0xFFFFB47A)

private val ColorHiDefault = Color(0xFFFFFFFF)
private val ColorEdgeDefault = Color(0xFFFF9A57)
private val ColorLowDefault = Color(0xFFF5EDE7).copy(alpha = 0.30f)
private val ColorHiLow = Color(0xFFFFE3E7)
private val ColorEdgeLow = Color(0xFFFF6B82)
private val BreatheEasing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

internal enum class CopyFeedbackState { IDLE, COPIED, FAILED }

@Composable
internal fun WidgetRevealOverlay(
    accounts: List<OnyxAccount>,
    initialSlotIndex: Int,
    isSmallMode: Boolean,
    sourceBounds: Rect?,
    onSelectSlotPersist: (Int) -> Unit,
    onCopyCode: (String) -> Boolean,
    onDismiss: () -> Unit,
    nowMsProvider: () -> Long = { System.currentTimeMillis() },
    elapsedMsProvider: () -> Long = { SystemClock.elapsedRealtime() },
    reducedMotionOverride: Boolean? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val reducedMotion = reducedMotionOverride ?: remember(context) { isReducedMotionActive(context) }

    var activeSlot by remember(accounts) {
        mutableIntStateOf(initialSlotIndex.coerceIn(0, (accounts.size - 1).coerceAtLeast(0)))
    }
    var copyFeedback by remember { mutableStateOf(CopyFeedbackState.IDLE) }
    var feedbackEpoch by remember { mutableIntStateOf(0) }

    // 30-second auto-dismiss timer matching SHOW = 30000
    LaunchedEffect(Unit) {
        delay(REVEAL_TIMEOUT_MS)
        onDismiss()
    }

    // 1500ms copy feedback reset
    LaunchedEffect(feedbackEpoch) {
        if (copyFeedback != CopyFeedbackState.IDLE) {
            delay(COPY_FEEDBACK_MS)
            copyFeedback = CopyFeedbackState.IDLE
        }
    }

    val lifecycleStarted = remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val update = {
            lifecycleStarted.value = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        }
        update()
        val obs = LifecycleEventObserver { _, _ -> update() }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val wallClockMs = remember { mutableLongStateOf(nowMsProvider()) }
    val frameElapsedMs = remember { mutableLongStateOf(elapsedMsProvider()) }

    LaunchedEffect(lifecycleStarted.value, reducedMotion) {
        if (!lifecycleStarted.value) return@LaunchedEffect
        if (reducedMotion) {
            while (true) {
                wallClockMs.longValue = nowMsProvider()
                frameElapsedMs.longValue = elapsedMsProvider()
                delay(250L)
            }
        } else {
            while (true) {
                withInfiniteAnimationFrameNanos {
                    wallClockMs.longValue = nowMsProvider()
                    frameElapsedMs.longValue = elapsedMsProvider()
                }
            }
        }
    }

    // Track per-account TOTP step so switching accounts preserves bornElapsedMs (no false 900ms replay),
    // while rollover to a new TOTP step triggers the 900ms refill immediately.
    val initialWallSec = remember { nowMsProvider() / 1000L }
    val initialElapsedMs = remember { elapsedMsProvider() }
    val lastStepByAccount = remember(accounts) {
        mutableStateMapOf<String, Long>().apply {
            accounts.forEach { acc ->
                val step = if (acc.isHotp) acc.counter else Math.floorDiv(initialWallSec, acc.effectivePeriod.toLong())
                put(acc.id, step)
            }
        }
    }
    var bornElapsedMs by remember { mutableLongStateOf(initialElapsedMs) }
    var lowEnteredElapsedMs by remember { mutableStateOf<Long?>(null) }

    val activeAccount = accounts.getOrNull(activeSlot) ?: accounts.firstOrNull() ?: return
    val summary = remember(activeAccount) { WidgetAccountSummaryMapper.fromAccount(activeAccount) }

    val safePeriod = activeAccount.effectivePeriod.coerceAtLeast(1)
    val periodMs = safePeriod * 1000L
    val currentWallMs = wallClockMs.longValue
    val currentWallSec = currentWallMs / 1000L
    val currentElapsedMs = frameElapsedMs.longValue

    val currentStep = if (activeAccount.isHotp) {
        activeAccount.counter
    } else {
        Math.floorDiv(currentWallSec, safePeriod.toLong())
    }
    val trackedStep = lastStepByAccount[activeAccount.id]
    if (trackedStep != null && currentStep > trackedStep) {
        lastStepByAccount[activeAccount.id] = currentStep
        bornElapsedMs = currentElapsedMs
        lowEnteredElapsedMs = null
    }

    val remMs = if (activeAccount.isHotp) periodMs else (periodMs - (currentWallMs % periodMs))
    val remainingSec = if (activeAccount.isHotp) safePeriod else ceil(remMs / 1000.0).toInt().coerceIn(1, safePeriod)
    val isLow = !activeAccount.isHotp && remainingSec <= 5
    if (!isLow) {
        lowEnteredElapsedMs = null
    } else if (lowEnteredElapsedMs == null) {
        lowEnteredElapsedMs = currentElapsedMs
    }

    val rawProgress = if (activeAccount.isHotp) 1f else (remMs.toFloat() / periodMs.toFloat()).coerceIn(0f, 1f)
    val displayedProgress = if (activeAccount.isHotp) {
        1f
    } else {
        computeDisplayedProgress(
            rawProgress = rawProgress,
            elapsedSinceBornMs = currentElapsedMs - bornElapsedMs,
            remainingSeconds = remainingSec,
            period = safePeriod,
            reducedMotion = reducedMotion
        )
    }

    val breatheAlpha = if (isLow && !reducedMotion && lowEnteredElapsedMs != null) {
        val cyclePos = ((currentElapsedMs - lowEnteredElapsedMs!!).coerceAtLeast(0L) % 1000L) / 1000f
        val tri = if (cyclePos <= 0.5f) cyclePos * 2f else (1f - cyclePos) * 2f
        1f - 0.28f * BreatheEasing.transform(tri)
    } else {
        1f
    }

    val liveRawCode = TotpGenerator.generateCodeForAccountOrNull(activeAccount, currentWallSec)
    val copyAction: () -> Unit = {
        val raw = TotpGenerator.generateCodeForAccountOrNull(activeAccount, nowMsProvider() / 1000L)
        copyFeedback = if (raw != null && onCopyCode(raw)) {
            CopyFeedbackState.COPIED
        } else {
            CopyFeedbackState.FAILED
        }
        feedbackEpoch++
    }

    val safeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout).asPaddingValues()
    val scrimInteraction = remember { MutableInteractionSource() }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .testTag("widget_reveal_scrim")
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(
                    interactionSource = scrimInteraction,
                    indication = null,
                    onClick = onDismiss
                )
        )

        val maxH = constraints.maxHeight
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(safeInsets)
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
        val cardEstHeightPx = with(density) { (if (isSmallMode) 176.dp else 182.dp).toPx() }
        val topInsetPx = with(density) { safeInsets.calculateTopPadding().toPx() + 16.dp.toPx() }
        val targetTopPx = sourceBounds?.let { bounds ->
            val maxOffset = (maxH - cardEstHeightPx).coerceAtLeast(0f)
            (bounds.centerY() - cardEstHeightPx * 0.5f - topInsetPx).coerceIn(0f, maxOffset)
        }
        val cardTopDp = targetTopPx?.let { with(density) { it.toDp() } }

        val cardWrapperModifier = Modifier
            .then(
                if (cardTopDp != null) {
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = cardTopDp)
                } else {
                    Modifier.align(Alignment.Center)
                }
            )
            .pointerInput(Unit) {
                detectTapGestures { /* consume taps inside card so scrim doesn't dismiss */ }
            }

        Box(modifier = cardWrapperModifier) {
            if (isSmallMode) {
                SmallRevealCard(
                    summary = summary,
                    rawCode = liveRawCode,
                    displayedProgress = displayedProgress,
                    remainingSec = remainingSec,
                    isLow = isLow,
                    breatheAlpha = breatheAlpha,
                    copyFeedback = copyFeedback,
                    onCopyClick = copyAction,
                    onHeaderClick = onDismiss
                )
            } else {
                LargeRevealCard(
                    accounts = accounts,
                    activeSlot = activeSlot,
                    activeAccount = activeAccount,
                    summary = summary,
                    rawCode = liveRawCode,
                    displayedProgress = displayedProgress,
                    remainingSec = remainingSec,
                    isLow = isLow,
                    breatheAlpha = breatheAlpha,
                    copyFeedback = copyFeedback,
                    onSelectSlot = { index ->
                        if (index in accounts.indices) {
                            activeSlot = index
                            onSelectSlotPersist(index)
                        }
                    },
                    onCopyClick = copyAction,
                    onHeaderClick = onDismiss
                )
            }
        }
        }
    }
}

@Composable
private fun LargeRevealCard(
    accounts: List<OnyxAccount>,
    activeSlot: Int,
    activeAccount: OnyxAccount,
    summary: WidgetAccountSummary,
    rawCode: String?,
    displayedProgress: Float,
    remainingSec: Int,
    isLow: Boolean,
    breatheAlpha: Float,
    copyFeedback: CopyFeedbackState,
    onSelectSlot: (Int) -> Unit,
    onCopyClick: () -> Unit,
    onHeaderClick: () -> Unit
) {
    val outerShape = RoundedCornerShape(38.dp)
    val innerShape = RoundedCornerShape(37.dp)

    val stageInteraction = remember { MutableInteractionSource() }
    val stagePressed by stageInteraction.collectIsPressedAsState()
    val stageScale by animateFloatAsState(
        targetValue = if (stagePressed) 0.92f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "reveal_stage_press"
    )

    val codeLines = formatCodeForReveal(rawCode, twoLines = false)
    val codeFontSize = when {
        rawCode != null && rawCode.length >= 8 -> 34.sp
        else -> 42.sp
    }

    val hintText = when (copyFeedback) {
        CopyFeedbackState.COPIED -> stringResource(R.string.widget_reveal_copied)
        CopyFeedbackState.FAILED -> stringResource(R.string.widget_reveal_copy_failed)
        CopyFeedbackState.IDLE -> stringResource(R.string.widget_reveal_tap_copy)
    }

    Box(
        modifier = Modifier
            .testTag("widget_reveal_large_card")
            .widthIn(max = 350.dp)
            .fillMaxWidth()
            .shadow(
                elevation = 26.dp,
                shape = outerShape,
                ambientColor = Color.Black.copy(alpha = 0.55f),
                spotColor = Color.Black.copy(alpha = 0.55f)
            )
            .clip(outerShape)
            .drawBehind {
                drawRect(
                    brush = Brush.linearGradient(
                        0f to RevealRimColors[0],
                        0.38f to RevealRimColors[1],
                        1f to RevealRimColors[2],
                        start = Offset.Zero,
                        end = Offset(size.width * 0.46f, size.height)
                    )
                )
            }
            .padding(1.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 170.dp)
                .clip(innerShape)
                .background(RevealObsidian)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(RevealCopperWash, Color.Transparent),
                            center = Offset(0f, size.height),
                            radius = maxOf(size.width, size.height) * 0.9f
                        ),
                        radius = maxOf(size.width, size.height) * 0.9f,
                        center = Offset(0f, size.height)
                    )
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 140.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Header (.who) — tap to hide
                    val hideCd = stringResource(R.string.widget_reveal_hide_cd)
                    Row(
                        modifier = Modifier
                            .testTag("widget_reveal_header")
                            .fillMaxWidth()
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(
                                role = Role.Button,
                                onClickLabel = hideCd,
                                onClick = onHeaderClick
                            )
                            .semantics { contentDescription = hideCd }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF2B1B14))
                                .border(1.dp, Color(0x29FFFFFF), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = summary.badgeLetter,
                                color = RevealTextPrimary,
                                fontFamily = ThmanyahSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(9.dp))
                        Text(
                            text = summary.issuer,
                            color = RevealTextPrimary,
                            fontFamily = ThmanyahSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("widget_reveal_issuer")
                        )
                        if (summary.accountName.isNotBlank()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = summary.accountName,
                                color = RevealTextSecondary,
                                fontFamily = ThmanyahSansFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                    }

                    // Live OTP Stage (.stage) — tap to copy
                    val copyCd = stringResource(R.string.widget_reveal_copy_cd)
                    Box(
                        modifier = Modifier
                            .testTag("widget_reveal_copy_button")
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .scale(stageScale)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = stageInteraction,
                                indication = null,
                                role = Role.Button,
                                onClickLabel = copyCd,
                                onClick = onCopyClick
                            )
                            .semantics { contentDescription = copyCd },
                        contentAlignment = Alignment.Center
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            WidgetRevealTimerText(
                                lines = codeLines,
                                remainingSeconds = remainingSec,
                                displayedProgress = displayedProgress,
                                isLow = isLow,
                                breatheAlpha = breatheAlpha,
                                fontSize = codeFontSize,
                                lineHeight = if (codeFontSize <= 34.sp) 38.sp else 46.sp
                            )
                        }
                    }

                    // Footer (.foot.live)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = hintText,
                            color = RevealFooterCopper,
                            fontFamily = ThmanyahSerifTextFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("widget_reveal_footer_hint")
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = if (activeAccount.isHotp) {
                                    "#${activeAccount.counter}"
                                } else {
                                    "${remainingSec}s"
                                },
                                color = RevealFooterCopper,
                                fontFamily = ThmanyahSansFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                modifier = Modifier.testTag("widget_reveal_seconds")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                // Vertical gradient divider (.line)
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(
                            brush = Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0x24FFFFFF), Color.Transparent)
                            )
                        )
                )

                Spacer(modifier = Modifier.width(12.dp))

                // 3-Account Switcher Column (.accts)
                Column(
                    modifier = Modifier
                        .width(42.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val slotCount = accounts.size.coerceAtMost(WidgetSelectionStore.MAX_WIDGET_ACCOUNTS)
                    for (slotIndex in 0 until slotCount) {
                        val slotAccount = accounts[slotIndex]
                        val slotSummary = remember(slotAccount) { WidgetAccountSummaryMapper.fromAccount(slotAccount) }
                        val isPressed = slotIndex == activeSlot
                        val dotAlpha by animateFloatAsState(
                            targetValue = if (isPressed) 1f else 0.42f,
                            animationSpec = tween(durationMillis = 200),
                            label = "reveal_slot_alpha_$slotIndex"
                        )
                        val dotScale by animateFloatAsState(
                            targetValue = if (isPressed) 1.12f else 1f,
                            animationSpec = tween(durationMillis = 200),
                            label = "reveal_slot_scale_$slotIndex"
                        )
                        val slotCd = stringResource(R.string.widget_slot_select_cd, slotSummary.issuer)

                        Box(
                            modifier = Modifier
                                .testTag("widget_reveal_slot_$slotIndex")
                                .size(42.dp)
                                .clip(CircleShape)
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = slotCd,
                                    onClick = { onSelectSlot(slotIndex) }
                                )
                                .semantics {
                                    contentDescription = slotCd
                                    selected = isPressed
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .scale(dotScale)
                                    .alpha(dotAlpha)
                                    .clip(CircleShape)
                                    .background(Color(slotSummary.accentColorArgb)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = slotSummary.circleInitial,
                                    color = Color.White,
                                    fontFamily = ThmanyahSansFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallRevealCard(
    summary: WidgetAccountSummary,
    rawCode: String?,
    displayedProgress: Float,
    remainingSec: Int,
    isLow: Boolean,
    breatheAlpha: Float,
    copyFeedback: CopyFeedbackState,
    onCopyClick: () -> Unit,
    onHeaderClick: () -> Unit
) {
    val outerShape = RoundedCornerShape(38.dp)
    val innerShape = RoundedCornerShape(37.dp)

    val stageInteraction = remember { MutableInteractionSource() }
    val stagePressed by stageInteraction.collectIsPressedAsState()
    val stageScale by animateFloatAsState(
        targetValue = if (stagePressed) 0.92f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "small_reveal_stage_press"
    )

    val codeLines = formatCodeForReveal(rawCode, twoLines = true)
    val codeFontSize = if (rawCode != null && rawCode.length >= 8) 22.sp else 25.sp
    val codeLineHeight = if (rawCode != null && rawCode.length >= 8) 25.sp else 27.sp

    Box(
        modifier = Modifier
            .testTag("widget_reveal_small_card")
            .width(176.dp)
            .heightIn(min = 169.dp)
            .shadow(
                elevation = 26.dp,
                shape = outerShape,
                ambientColor = Color.Black.copy(alpha = 0.55f),
                spotColor = Color.Black.copy(alpha = 0.55f)
            )
            .clip(outerShape)
            .drawBehind {
                drawRect(
                    brush = Brush.linearGradient(
                        0f to RevealRimColors[0],
                        0.38f to RevealRimColors[1],
                        1f to RevealRimColors[2],
                        start = Offset.Zero,
                        end = Offset(size.width * 0.46f, size.height)
                    )
                )
            }
            .padding(1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 167.dp)
                .clip(innerShape)
                .background(RevealObsidian)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(RevealCopperWash, Color.Transparent),
                            center = Offset(0f, size.height),
                            radius = maxOf(size.width, size.height)
                        ),
                        radius = maxOf(size.width, size.height),
                        center = Offset(0f, size.height)
                    )
                }
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            val hideCd = stringResource(R.string.widget_reveal_hide_cd)
            Row(
                modifier = Modifier
                    .testTag("widget_reveal_header")
                    .fillMaxWidth()
                    .heightIn(min = 38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        role = Role.Button,
                        onClickLabel = hideCd,
                        onClick = onHeaderClick
                    )
                    .semantics { contentDescription = hideCd },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF2B1B14))
                        .border(1.dp, Color(0x29FFFFFF), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = summary.badgeLetter,
                        color = RevealTextPrimary,
                        fontFamily = ThmanyahSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.width(9.dp))
                Text(
                    text = summary.issuer,
                    color = RevealTextPrimary,
                    fontFamily = ThmanyahSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("widget_reveal_issuer")
                )
            }

            val copyCd = stringResource(R.string.widget_reveal_copy_cd)
            Box(
                modifier = Modifier
                    .testTag("widget_reveal_copy_button")
                    .fillMaxWidth()
                    .heightIn(min = 96.dp)
                    .scale(stageScale)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(
                        interactionSource = stageInteraction,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = copyCd,
                        onClick = onCopyClick
                    )
                    .semantics { contentDescription = copyCd },
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    WidgetRevealTimerText(
                        lines = codeLines,
                        remainingSeconds = remainingSec,
                        displayedProgress = displayedProgress,
                        isLow = isLow,
                        breatheAlpha = breatheAlpha,
                        fontSize = codeFontSize,
                        lineHeight = codeLineHeight
                    )
                }

                if (copyFeedback != CopyFeedbackState.IDLE) {
                    val feedbackText = stringResource(
                        if (copyFeedback == CopyFeedbackState.COPIED) R.string.widget_reveal_copied
                        else R.string.widget_reveal_copy_failed
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xE61F140E))
                            .border(1.dp, Color(0x40EC722B), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = feedbackText,
                            color = RevealFooterCopper,
                            fontFamily = ThmanyahSerifTextFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            modifier = Modifier.testTag("widget_reveal_footer_hint")
                        )
                    }
                }
            }
        }
    }
}

/**
 * Renders 1-line or 2-line OTP digits with exact `OnyxCodeTimerGlow` luminance progression,
 * 0.24 * fontSize Gaussian bloom, and `<= 5s` crimson breathing alpha.
 */
@Composable
private fun WidgetRevealTimerText(
    lines: List<String>,
    remainingSeconds: Int,
    displayedProgress: Float,
    isLow: Boolean,
    breatheAlpha: Float,
    fontSize: TextUnit,
    lineHeight: TextUnit
) {
    val density = LocalDensity.current
    val fontFamilyResolver = LocalFontFamilyResolver.current
    val textMeasurer = rememberTextMeasurer()

    val style = remember(fontSize) {
        TextStyle(
            fontFamily = ThmanyahSansFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            letterSpacing = 1.sp,
            fontFeatureSettings = "tnum"
        )
    }

    val measuredLines = remember(lines, style) {
        lines.map { line ->
            textMeasurer.measure(
                text = AnnotatedString(line),
                style = style,
                maxLines = 1,
                softWrap = false,
                layoutDirection = LayoutDirection.Ltr
            )
        }
    }

    val resolvedTypeface = remember(fontFamilyResolver) {
        @Suppress("UNCHECKED_CAST")
        fontFamilyResolver.resolve(
            fontFamily = ThmanyahSansFamily,
            fontWeight = FontWeight.Bold
        ).value as Typeface
    }

    val fontSizePx = with(density) { fontSize.toPx() }
    val lineHeightPx = with(density) { lineHeight.toPx() }
    val letterSpacingPx = with(density) { 1.sp.toPx() }
    val blurRadiusPx = fontSizePx * BLUR_TO_FONT_RATIO

    val totalWidthPx = measuredLines.maxOfOrNull { it.size.width } ?: 1
    val totalHeightPx = if (measuredLines.size <= 1) {
        measuredLines.firstOrNull()?.size?.height?.toFloat() ?: lineHeightPx
    } else {
        lineHeightPx * (measuredLines.size - 1) + (measuredLines.lastOrNull()?.size?.height ?: 0)
    }

    val widthDp = with(density) { totalWidthPx.toDp() }
    val heightDp = with(density) { totalHeightPx.toDp() }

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

    val remainingStateText = pluralStringResource(R.plurals.seconds_remaining_a11y, remainingSeconds, remainingSeconds)
    val accessibilityCode = lines.joinToString(" ")

    Canvas(
        modifier = Modifier
            .testTag("widget_reveal_code_text")
            .size(width = widthDp, height = heightDp)
            .semantics {
                text = AnnotatedString(accessibilityCode)
                stateDescription = remainingStateText
            }
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val stops = computeTimerGlowStops(displayedProgress)
        val hi = if (isLow) ColorHiLow else ColorHiDefault
        val edge = if (isLow) ColorEdgeLow else ColorEdgeDefault
        val lo = ColorLowDefault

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
        } else {
            glowPaint.shader = null
        }

        measuredLines.forEachIndexed { idx, layoutResult ->
            val topY = idx * lineHeightPx
            val lineW = layoutResult.size.width.toFloat()
            val lineX = (w - lineW) * 0.5f

            translate(left = lineX, top = topY) {
                layoutResult.multiParagraph.paint(canvas = drawContext.canvas, brush = textBrush)
            }

            if (stops.hasGlow && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val glowMeasuredW = glowPaint.measureText(lines[idx])
                val glowX = (w - glowMeasuredW) * 0.5f
                nativeCanvas.drawText(lines[idx], glowX, topY + layoutResult.firstBaseline, glowPaint)
            }
        }

        if (needsLayer) {
            nativeCanvas.restoreToCount(saveCount)
        }
    }
}

internal fun formatCodeForReveal(rawCode: String?, twoLines: Boolean): List<String> {
    val code = rawCode ?: return if (twoLines) listOf("•••", "•••") else listOf("••• •••")
    return when {
        code.length == 6 && twoLines -> listOf(code.substring(0, 3), code.substring(3, 6))
        code.length == 6 -> listOf("${code.substring(0, 3)} ${code.substring(3, 6)}")
        code.length == 8 && twoLines -> listOf(code.substring(0, 4), code.substring(4, 8))
        code.length == 8 -> listOf("${code.substring(0, 4)} ${code.substring(4, 8)}")
        code.length == 5 && twoLines -> listOf(code.substring(0, 3), code.substring(3, 5))
        else -> listOf(code)
    }
}

private fun isReducedMotionActive(context: Context): Boolean {
    val scale = runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }.getOrDefault(1f)
    if (scale == 0f) return true
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !ValueAnimator.areAnimatorsEnabled()
}
