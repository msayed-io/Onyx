package com.example.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

internal object PinFoldersMotionTokens {
    /** Menu pop-in overshoot spring: cubic-bezier(.2, 1.25, .35, 1) */
    val MenuPopEasing: Easing = CubicBezierEasing(0.2f, 1.25f, 0.35f, 1.0f)

    /** Done button morph overshoot spring: cubic-bezier(.2, 1.3, .35, 1) */
    val DoneMorphEasing: Easing = CubicBezierEasing(0.2f, 1.3f, 0.35f, 1.0f)

    /** Header capsule expand/collapse easing: cubic-bezier(.3, .9, .3, 1) */
    val CapsuleExpandEasing: Easing = CubicBezierEasing(0.3f, 0.9f, 0.3f, 1.0f)

    const val MENU_OPEN_SCALE_MS = 450
    const val MENU_OPEN_ALPHA_MS = 140
    const val MENU_CLOSE_MS = 200
    const val SCRIM_DIM_MS = 250
    const val DONE_MORPH_MS = 450
    const val CAPSULE_EXPAND_MS = 400
    const val FILTER_SHRINK_MS = 350
    const val NEIGHBOR_SWAP_MS = 250
}

@Composable
internal fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) { isPinFoldersReducedMotionEnabled(context) }
}

internal fun isPinFoldersReducedMotionEnabled(context: Context): Boolean {
    return runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    }.getOrDefault(false)
}

internal fun effectiveDuration(ms: Int, reducedMotion: Boolean): Int =
    if (reducedMotion) 0 else ms

internal fun effectiveEasing(easing: Easing, reducedMotion: Boolean): Easing =
    if (reducedMotion) LinearEasing else easing
