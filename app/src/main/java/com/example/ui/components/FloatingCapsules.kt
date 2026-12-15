package com.example.ui.components

import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBackIos
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.example.R
import com.example.ui.theme.Label
import com.example.ui.theme.OnyxAccent
import com.example.ui.theme.OnyxGlowDeep
import com.example.ui.theme.OnyxShapes
import com.example.ui.theme.SystemBackground
import com.example.ui.theme.ThmanyahSerifDisplayFamily

private val CapsuleShape = OnyxShapes.Capsule

/** Unified Apple iOS 26/27 continuous squircle card shape (26dp G2 curvature). */
val CardShape = OnyxShapes.Card

/** Standard top content clearance beneath the visible status bar/cutout + 64dp floating header band. */
@Composable
fun onyxHeaderContentTopPadding(extra: Dp = 16.dp): Dp =
    WindowInsets.statusBars
        .union(WindowInsets.displayCutout)
        .asPaddingValues()
        .calculateTopPadding() + 64.dp + extra

/**
 * Configures bottom sheet / dialog windows for full edge-to-edge with visible white status bar icons
 * AND enforces FLAG_SECURE so screenshots/screen-recording are blocked even while dragging a sheet.
 */
@Composable
fun ConfigureEdgeToEdgeDialogWindow() {
    val view = LocalView.current
    SideEffect {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        WindowCompat.getInsetsController(window, window.decorView).apply {
            show(WindowInsetsCompat.Type.statusBars())
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
    }
}

/**
 * Apple iOS-aligned floating header:
 * - When [backButton] is present, the back button sits on the leading edge
 *   ([Alignment.CenterStart]: RIGHT in RTL Arabic, LEFT in LTR English) and the title pill
 *   sits on the trailing edge ([Alignment.CenterEnd]: LEFT in RTL Arabic, RIGHT in LTR English).
 * - When [backButton] is null (e.g. Settings / Search), the title pill sits on the leading
 *   edge ([Alignment.CenterStart]) and any [trailingIcon] (e.g. Cancel) sits on [Alignment.CenterEnd].
 */
@Composable
fun FloatingHeaderCapsule(
    title: String,
    backButton: (@Composable () -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    FloatingHeaderFrame(modifier = modifier) {
        if (backButton != null) {
            FloatingCapsuleSurface(modifier = Modifier.align(Alignment.CenterStart)) {
                Box(contentAlignment = Alignment.Center) { backButton() }
            }

            FloatingCapsuleSurface(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(start = 58.dp)
            ) {
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .padding(start = if (leadingIcon != null) 12.dp else 18.dp, end = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (leadingIcon != null) {
                        Box(
                            modifier = Modifier.size(28.dp),
                            contentAlignment = Alignment.Center
                        ) { leadingIcon() }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    OnyxHorizontalText(
                        text = title,
                        fontFamily = ThmanyahSerifDisplayFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Label,
                        minFontSize = 12.sp
                    )
                }
            }
        } else {
            FloatingCapsuleSurface(modifier = Modifier.align(Alignment.CenterStart)) {
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .padding(start = if (leadingIcon != null) 12.dp else 18.dp, end = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (leadingIcon != null) {
                        Box(
                            modifier = Modifier.size(28.dp),
                            contentAlignment = Alignment.Center
                        ) { leadingIcon() }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    OnyxHorizontalText(
                        text = title,
                        fontFamily = ThmanyahSerifDisplayFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Label,
                        minFontSize = 13.sp,
                        modifier = Modifier.widthIn(max = 240.dp)
                    )
                }
            }

            if (trailingIcon != null) {
                FloatingCapsuleSurface(modifier = Modifier.align(Alignment.CenterEnd)) {
                    Box(contentAlignment = Alignment.Center) { trailingIcon() }
                }
            }
        }
    }
}

/**
 * Unified close/back control: a perfect 48dp circle capsule with the AutoMirrored iOS back chevron
 * (points RIGHT `>` in RTL Arabic, points LEFT `<` in LTR English).
 */
@Composable
fun CapsuleCloseButton(
    onClick: () -> Unit,
    testTag: String,
    contentDescription: String? = null
) {
    val resolvedDescription = contentDescription ?: stringResource(R.string.cd_back)
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBackIos,
            contentDescription = resolvedDescription,
            tint = Label,
            modifier = Modifier
                .offset(x = 3.dp)
                .size(16.dp)
        )
    }
}

@Composable
fun FloatingCapsuleHeader(
    startContent: (@Composable BoxScope.() -> Unit)? = null,
    endContent: (@Composable BoxScope.() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    FloatingHeaderFrame(modifier = modifier) {
        if (startContent != null) {
            FloatingCapsuleSurface(
                modifier = Modifier.align(Alignment.CenterStart),
                content = startContent
            )
        }

        if (endContent != null) {
            FloatingCapsuleSurface(
                modifier = Modifier.align(Alignment.CenterEnd),
                content = endContent
            )
        }
    }
}

@Composable
private fun FloatingHeaderFrame(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val topSafeInsets = WindowInsets.statusBars
        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(topSafeInsets)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .height(48.dp),
        content = content
    )
}

@Composable
private fun FloatingCapsuleSurface(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .shadow(
                elevation = 18.dp,
                shape = CapsuleShape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.45f),
                spotColor = Color.Black.copy(alpha = 0.55f)
            )
            .shadow(
                elevation = 2.dp,
                shape = CapsuleShape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.56f),
                spotColor = Color.Black.copy(alpha = 0.62f)
            )
            .onyxCardSurface(shape = CapsuleShape, elevated = false),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun TopVignetteOverlay() {
    val statusBarTop = WindowInsets.statusBars
        .union(WindowInsets.displayCutout)
        .asPaddingValues()
        .calculateTopPadding()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(statusBarTop + 84.dp)
            .background(
                Brush.verticalGradient(
                    0.0f to SystemBackground.copy(alpha = 0.28f),
                    0.48f to OnyxGlowDeep.copy(alpha = 0.14f),
                    1.0f to Color.Transparent
                )
            )
    )
}

/**
 * Renders a headline, title, or row label strictly on a single horizontal line so adjacent
 * words never stack vertically on top of one another. Only scales down slightly if the
 * available horizontal space or system font scale would otherwise force a line break.
 */
@Composable
fun OnyxHorizontalText(
    text: String,
    fontFamily: FontFamily,
    fontWeight: FontWeight,
    fontSize: TextUnit,
    color: Color,
    modifier: Modifier = Modifier,
    minFontSize: TextUnit = 12.sp,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = TextOverflow.Ellipsis
) {
    var fittedSize by remember(text, fontSize) { mutableStateOf(fontSize) }
    Text(
        text = text,
        fontFamily = fontFamily,
        fontWeight = fontWeight,
        fontSize = fittedSize,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = overflow,
        textAlign = textAlign,
        onTextLayout = { result ->
            if (result.didOverflowWidth && fittedSize.value > minFontSize.value) {
                fittedSize = (fittedSize.value - 1f).coerceAtLeast(minFontSize.value).sp
            }
        },
        modifier = modifier
    )
}
