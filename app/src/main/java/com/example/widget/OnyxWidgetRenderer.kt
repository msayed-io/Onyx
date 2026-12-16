package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import com.example.R
import com.example.crypto.TotpGenerator
import com.example.model.OnyxAccount
import kotlin.math.ceil

/**
 * Builds API 29–36 compatible [RemoteViews] for Onyx Large (`350:170`) and Small (`169:169`) widgets.
 *
 * Security invariants:
 * - Zero OTP codes or secrets are read or rendered unless [WidgetRevealSession.isSessionActive]
 *   is true AND verified [OnyxAccount] records are supplied in-process.
 * - Live OTP digits are rendered purely as a bitmap with zero `contentDescription` / text leak.
 * - Uses zero reflection methods blocked on Android 10 (API 29) such as `setAlpha` or `setScaleX`.
 */
object OnyxWidgetRenderer {

    private val LARGE_SLOT_IDS = intArrayOf(
        R.id.widget_slot_0,
        R.id.widget_slot_1,
        R.id.widget_slot_2
    )

    private val LARGE_SLOT_IMG_IDS = intArrayOf(
        R.id.widget_slot_0_img,
        R.id.widget_slot_1_img,
        R.id.widget_slot_2_img
    )

    private const val LARGE_COMPACT_MIN_WIDTH_DP = 230
    private const val SMALL_COMPACT_MIN_DIM_DP = 145

    private const val COLOR_FOOTER_OPEN = 0xFFFFB47A.toInt()
    private const val COLOR_FOOTER_LOW = 0xFFFF6B82.toInt()

    private data class LiveRenderSnapshot(
        val codeBitmap: Bitmap,
        val remainingSec: Int,
        val isLow: Boolean,
        val copyFeedback: Int,
        val showCountdown: Boolean
    )

    fun renderLargeWidget(
        context: Context,
        appWidgetId: Int,
        options: Bundle?,
        state: WidgetResolvedState,
        providerClass: Class<*> = OnyxLargeWidgetProvider::class.java,
        reducedMotionOverride: Boolean = false
    ): RemoteViews {
        val liveSnapshot = resolveLiveSnapshot(
            context = context,
            state = state,
            isLarge = true,
            reducedMotion = reducedMotionOverride
        )

        val compact = lazy {
            buildLargeRemoteViews(
                context = context,
                appWidgetId = appWidgetId,
                state = state,
                isCompact = true,
                providerClass = providerClass,
                liveSnapshot = liveSnapshot
            )
        }
        val standard = lazy {
            buildLargeRemoteViews(
                context = context,
                appWidgetId = appWidgetId,
                state = state,
                isCompact = false,
                providerClass = providerClass,
                liveSnapshot = liveSnapshot
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return RemoteViews(
                mapOf(
                    SizeF(180f, 110f) to compact.value,
                    SizeF(250f, 110f) to standard.value,
                    SizeF(350f, 170f) to standard.value
                )
            )
        }

        val minWidth = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250) ?: 250
        val useCompact = minWidth in 1 until LARGE_COMPACT_MIN_WIDTH_DP
        return if (useCompact) compact.value else standard.value
    }

    fun renderSmallWidget(
        context: Context,
        appWidgetId: Int,
        options: Bundle?,
        state: WidgetResolvedState,
        providerClass: Class<*> = OnyxSmallWidgetProvider::class.java,
        reducedMotionOverride: Boolean = false
    ): RemoteViews {
        val liveSnapshot = resolveLiveSnapshot(
            context = context,
            state = state,
            isLarge = false,
            reducedMotion = reducedMotionOverride
        )

        val compact = lazy {
            buildSmallRemoteViews(
                context = context,
                appWidgetId = appWidgetId,
                state = state,
                isCompact = true,
                providerClass = providerClass,
                liveSnapshot = liveSnapshot
            )
        }
        val standard = lazy {
            buildSmallRemoteViews(
                context = context,
                appWidgetId = appWidgetId,
                state = state,
                isCompact = false,
                providerClass = providerClass,
                liveSnapshot = liveSnapshot
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return RemoteViews(
                mapOf(
                    SizeF(110f, 110f) to compact.value,
                    SizeF(169f, 169f) to standard.value
                )
            )
        }

        val minWidth = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 169) ?: 169
        val minHeight = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 169) ?: 169
        val useCompact = (minWidth in 1 until SMALL_COMPACT_MIN_DIM_DP) ||
            (minHeight in 1 until SMALL_COMPACT_MIN_DIM_DP)
        return if (useCompact) compact.value else standard.value
    }

    private fun resolveLiveSnapshot(
        context: Context,
        state: WidgetResolvedState,
        isLarge: Boolean,
        reducedMotion: Boolean
    ): LiveRenderSnapshot? {
        val activeSummary = state.activeAccount ?: return null
        if (!WidgetRevealSession.isSessionActive(context)) return null

        val (verifiedAccounts, _) = WidgetAccountsResolver.loadVerifiedWidgetAccounts(context)
        val liveAccount = verifiedAccounts.firstOrNull { it.id == activeSummary.id } ?: return null

        val nowWallMs = WidgetRevealSession.currentNowWallMs()
        val nowElapsedMs = WidgetRevealSession.currentNowElapsedMs()
        val period = liveAccount.period.coerceAtLeast(1)
        val periodMs = period * 1000L
        val remMs = periodMs - (nowWallMs % periodMs)
        val ceilSec = ceil(remMs / 1000.0).toInt().coerceIn(1, period)
        val currentStep = nowWallMs / periodMs
        val bornElapsedMs = WidgetRevealSession.getBornElapsedMs(context, currentStep)

        val rawCode = TotpGenerator.generateCodeForAccountOrNull(
            account = liveAccount,
            timeSeconds = nowWallMs / 1000L
        ).orEmpty()
        if (rawCode.isEmpty()) return null

        val codeBitmap = WidgetCanvasRenderer.renderLiveCodeBitmap(
            context = context,
            rawCode = rawCode,
            digits = liveAccount.digits,
            period = period,
            isLarge = isLarge,
            nowWallMs = nowWallMs,
            nowElapsedMs = nowElapsedMs,
            bornElapsedMs = bornElapsedMs,
            reducedMotion = reducedMotion
        )
        val isLow = !liveAccount.isHotp && ceilSec <= 5
        val feedback = WidgetRevealSession.getActiveCopyFeedback(context)
        return LiveRenderSnapshot(
            codeBitmap = codeBitmap,
            remainingSec = ceilSec,
            isLow = isLow,
            copyFeedback = feedback,
            showCountdown = !liveAccount.isHotp
        )
    }

    internal fun buildLargeRemoteViews(
        context: Context,
        appWidgetId: Int,
        state: WidgetResolvedState,
        isCompact: Boolean,
        providerClass: Class<*> = OnyxLargeWidgetProvider::class.java
    ): RemoteViews = buildLargeRemoteViews(
        context = context,
        appWidgetId = appWidgetId,
        state = state,
        isCompact = isCompact,
        providerClass = providerClass,
        liveSnapshot = resolveLiveSnapshot(context, state, isLarge = true, reducedMotion = false)
    )

    private fun buildLargeRemoteViews(
        context: Context,
        appWidgetId: Int,
        state: WidgetResolvedState,
        isCompact: Boolean,
        providerClass: Class<*>,
        liveSnapshot: LiveRenderSnapshot?
    ): RemoteViews {
        val layoutId = if (isCompact) R.layout.onyx_widget_large_compact else R.layout.onyx_widget_large
        val rv = RemoteViews(context.packageName, layoutId)
        val active = state.activeAccount
        val isOpen = active != null && liveSnapshot != null

        rv.setImageViewBitmap(
            R.id.widget_large_bg,
            WidgetCanvasRenderer.getCardBackgroundBitmap(isLarge = true, isOpen = isOpen)
        )

        if (active == null) {
            rv.setImageViewBitmap(
                R.id.widget_large_letter_img,
                WidgetCanvasRenderer.getHeaderLetterBitmap(context, "")
            )
            rv.setTextViewText(R.id.widget_large_issuer, context.getString(R.string.no_accounts))
            rv.setTextViewText(R.id.widget_large_user, "")
            rv.setViewVisibility(R.id.widget_large_user, View.GONE)

            rv.setImageViewBitmap(R.id.widget_large_ghost, WidgetGhostBitmaps.getLargeGhostBitmap(context))
            rv.setImageViewBitmap(
                R.id.widget_large_unlock_btn,
                WidgetCanvasRenderer.getUnlockIconBitmap(isLarge = true, isLow = false)
            )
            rv.setViewVisibility(R.id.widget_large_ghost, View.VISIBLE)
            rv.setViewVisibility(R.id.widget_large_unlock_btn, View.VISIBLE)
            rv.setViewVisibility(R.id.widget_large_live_code, View.GONE)
            rv.setViewVisibility(R.id.widget_large_footer, View.VISIBLE)
            rv.setViewVisibility(R.id.widget_large_footer_live, View.GONE)

            val emptyIntent = WidgetIntents.openAppIntent(context, appWidgetId, WidgetIntents.MODE_LARGE)
            rv.setOnClickPendingIntent(R.id.widget_large_who, emptyIntent)
            rv.setOnClickPendingIntent(R.id.widget_large_stage, emptyIntent)
            rv.setOnClickPendingIntent(R.id.widget_large_unlock_btn, emptyIntent)
            val emptyCd = context.getString(R.string.widget_empty_open_cd)
            rv.setContentDescription(R.id.widget_large_who, emptyCd)
            rv.setContentDescription(R.id.widget_large_stage, emptyCd)
            rv.setContentDescription(R.id.widget_large_unlock_btn, emptyCd)
        } else {
            rv.setImageViewBitmap(
                R.id.widget_large_letter_img,
                WidgetCanvasRenderer.getHeaderLetterBitmap(context, active.badgeLetter)
            )
            rv.setTextViewText(R.id.widget_large_issuer, active.issuer)
            if (!isCompact && active.accountName.isNotBlank()) {
                rv.setTextViewText(R.id.widget_large_user, active.accountName)
                rv.setViewVisibility(R.id.widget_large_user, View.VISIBLE)
            } else {
                rv.setTextViewText(R.id.widget_large_user, "")
                rv.setViewVisibility(R.id.widget_large_user, View.GONE)
            }

            if (isOpen && liveSnapshot != null) {
                rv.setViewVisibility(R.id.widget_large_ghost, View.GONE)
                rv.setViewVisibility(R.id.widget_large_unlock_btn, View.GONE)
                rv.setViewVisibility(R.id.widget_large_live_code, View.VISIBLE)
                rv.setImageViewBitmap(R.id.widget_large_live_code, liveSnapshot.codeBitmap)
                // Zero secret digits in accessibility descriptions
                rv.setContentDescription(
                    R.id.widget_large_live_code,
                    context.getString(R.string.widget_reveal_copy_cd)
                )

                rv.setViewVisibility(R.id.widget_large_footer, View.GONE)
                rv.setViewVisibility(R.id.widget_large_footer_live, View.VISIBLE)

                val hintRes = when (liveSnapshot.copyFeedback) {
                    WidgetRevealSession.FEEDBACK_COPIED -> R.string.widget_reveal_copied
                    WidgetRevealSession.FEEDBACK_FAILED -> R.string.widget_reveal_copy_failed
                    else -> R.string.widget_reveal_tap_copy
                }
                val footerColor = if (liveSnapshot.isLow) COLOR_FOOTER_LOW else COLOR_FOOTER_OPEN
                rv.setTextViewText(R.id.widget_large_footer_hint, context.getString(hintRes))
                rv.setTextColor(R.id.widget_large_footer_hint, footerColor)

                if (liveSnapshot.showCountdown) {
                    rv.setTextViewText(R.id.widget_large_footer_sec, "${liveSnapshot.remainingSec}s")
                    rv.setTextColor(R.id.widget_large_footer_sec, footerColor)
                    rv.setViewVisibility(R.id.widget_large_footer_sec, View.VISIBLE)
                } else {
                    rv.setTextViewText(R.id.widget_large_footer_sec, "")
                    rv.setViewVisibility(R.id.widget_large_footer_sec, View.GONE)
                }

                val relockPi = WidgetIntents.relockIntent(context, providerClass, appWidgetId)
                val copyPi = WidgetIntents.copyCodeIntent(context, providerClass, appWidgetId)
                rv.setOnClickPendingIntent(R.id.widget_large_who, relockPi)
                rv.setContentDescription(R.id.widget_large_who, context.getString(R.string.widget_reveal_hide_cd))
                rv.setOnClickPendingIntent(R.id.widget_large_stage, copyPi)
                rv.setOnClickPendingIntent(R.id.widget_large_live_code, copyPi)
                rv.setContentDescription(R.id.widget_large_stage, context.getString(R.string.widget_reveal_copy_cd))
            } else {
                rv.setImageViewBitmap(R.id.widget_large_ghost, WidgetGhostBitmaps.getLargeGhostBitmap(context))
                rv.setImageViewBitmap(
                    R.id.widget_large_unlock_btn,
                    WidgetCanvasRenderer.getUnlockIconBitmap(isLarge = true, isLow = false)
                )
                rv.setViewVisibility(R.id.widget_large_ghost, View.VISIBLE)
                rv.setViewVisibility(R.id.widget_large_unlock_btn, View.VISIBLE)
                rv.setViewVisibility(R.id.widget_large_live_code, View.GONE)
                rv.setViewVisibility(R.id.widget_large_footer, View.VISIBLE)
                rv.setViewVisibility(R.id.widget_large_footer_live, View.GONE)

                val revealIntent = WidgetIntents.revealIntent(
                    context = context,
                    mode = WidgetIntents.MODE_LARGE,
                    slotIndex = state.activeSlotIndex,
                    appWidgetId = appWidgetId
                )
                rv.setOnClickPendingIntent(R.id.widget_large_who, revealIntent)
                rv.setOnClickPendingIntent(R.id.widget_large_stage, revealIntent)
                rv.setOnClickPendingIntent(R.id.widget_large_unlock_btn, revealIntent)
                val revealCd = context.getString(R.string.widget_reveal_account_cd, active.issuer)
                rv.setContentDescription(R.id.widget_large_who, revealCd)
                rv.setContentDescription(R.id.widget_large_stage, revealCd)
                rv.setContentDescription(R.id.widget_large_unlock_btn, revealCd)
            }
        }

        val hasAccounts = state.accounts.isNotEmpty()
        for (slotIndex in LARGE_SLOT_IDS.indices) {
            val slotId = LARGE_SLOT_IDS[slotIndex]
            val imgId = LARGE_SLOT_IMG_IDS[slotIndex]
            val slotAccount = state.accounts.getOrNull(slotIndex)
            if (!hasAccounts) {
                // Empty state displays 3 muted #2A2420 circles at 0.42 opacity matching widgets-live.html
                rv.setViewVisibility(slotId, View.VISIBLE)
                rv.setImageViewBitmap(
                    imgId,
                    WidgetCanvasRenderer.getSlotDotBitmap(
                        context = context,
                        initial = "",
                        accentColorArgb = 0,
                        isActive = false,
                        isEmpty = true
                    )
                )
                rv.setContentDescription(slotId, null)
                rv.setOnClickPendingIntent(slotId, null)
            } else if (slotAccount == null) {
                rv.setViewVisibility(slotId, View.GONE)
                rv.setContentDescription(slotId, null)
                rv.setOnClickPendingIntent(slotId, null)
            } else {
                val isActiveSlot = slotIndex == state.activeSlotIndex
                rv.setViewVisibility(slotId, View.VISIBLE)
                rv.setImageViewBitmap(
                    imgId,
                    WidgetCanvasRenderer.getSlotDotBitmap(
                        context = context,
                        initial = slotAccount.circleInitial,
                        accentColorArgb = slotAccount.accentColorArgb,
                        isActive = isActiveSlot,
                        isEmpty = false
                    )
                )
                rv.setContentDescription(
                    slotId,
                    context.getString(R.string.widget_slot_select_cd, slotAccount.issuer)
                )
                rv.setOnClickPendingIntent(
                    slotId,
                    WidgetIntents.selectSlotIntent(context, providerClass, appWidgetId, slotIndex)
                )
            }
        }

        return rv
    }

    internal fun buildSmallRemoteViews(
        context: Context,
        appWidgetId: Int,
        state: WidgetResolvedState,
        isCompact: Boolean,
        providerClass: Class<*> = OnyxSmallWidgetProvider::class.java
    ): RemoteViews = buildSmallRemoteViews(
        context = context,
        appWidgetId = appWidgetId,
        state = state,
        isCompact = isCompact,
        providerClass = providerClass,
        liveSnapshot = resolveLiveSnapshot(context, state, isLarge = false, reducedMotion = false)
    )

    private fun buildSmallRemoteViews(
        context: Context,
        appWidgetId: Int,
        state: WidgetResolvedState,
        isCompact: Boolean,
        providerClass: Class<*>,
        liveSnapshot: LiveRenderSnapshot?
    ): RemoteViews {
        val layoutId = if (isCompact) R.layout.onyx_widget_small_compact else R.layout.onyx_widget_small
        val rv = RemoteViews(context.packageName, layoutId)
        val active = state.activeAccount
        val isOpen = active != null && liveSnapshot != null

        rv.setImageViewBitmap(
            R.id.widget_small_bg,
            WidgetCanvasRenderer.getCardBackgroundBitmap(isLarge = false, isOpen = isOpen)
        )

        if (active == null) {
            rv.setImageViewBitmap(
                R.id.widget_small_letter_img,
                WidgetCanvasRenderer.getHeaderLetterBitmap(context, "")
            )
            rv.setTextViewText(R.id.widget_small_issuer, context.getString(R.string.no_accounts))
            rv.setImageViewBitmap(R.id.widget_small_ghost, WidgetGhostBitmaps.getSmallGhostBitmap(context))
            rv.setImageViewBitmap(
                R.id.widget_small_unlock_btn,
                WidgetCanvasRenderer.getUnlockIconBitmap(isLarge = false, isLow = false)
            )
            rv.setViewVisibility(R.id.widget_small_ghost, View.VISIBLE)
            rv.setViewVisibility(R.id.widget_small_unlock_btn, View.VISIBLE)
            rv.setViewVisibility(R.id.widget_small_live_code, View.GONE)
            rv.setViewVisibility(R.id.widget_small_copy_pill, View.GONE)

            val emptyIntent = WidgetIntents.openAppIntent(context, appWidgetId, WidgetIntents.MODE_SMALL)
            rv.setOnClickPendingIntent(R.id.widget_small_who, emptyIntent)
            rv.setOnClickPendingIntent(R.id.widget_small_stage, emptyIntent)
            rv.setOnClickPendingIntent(R.id.widget_small_unlock_btn, emptyIntent)
            val emptyCd = context.getString(R.string.widget_empty_open_cd)
            rv.setContentDescription(R.id.widget_small_who, emptyCd)
            rv.setContentDescription(R.id.widget_small_stage, emptyCd)
            rv.setContentDescription(R.id.widget_small_unlock_btn, emptyCd)
        } else {
            rv.setImageViewBitmap(
                R.id.widget_small_letter_img,
                WidgetCanvasRenderer.getHeaderLetterBitmap(context, active.badgeLetter)
            )
            rv.setTextViewText(R.id.widget_small_issuer, active.issuer)

            if (isOpen && liveSnapshot != null) {
                rv.setViewVisibility(R.id.widget_small_ghost, View.GONE)
                rv.setViewVisibility(R.id.widget_small_unlock_btn, View.GONE)
                rv.setViewVisibility(R.id.widget_small_live_code, View.VISIBLE)
                rv.setImageViewBitmap(R.id.widget_small_live_code, liveSnapshot.codeBitmap)
                rv.setContentDescription(
                    R.id.widget_small_live_code,
                    context.getString(R.string.widget_reveal_copy_cd)
                )

                when (liveSnapshot.copyFeedback) {
                    WidgetRevealSession.FEEDBACK_COPIED -> {
                        rv.setTextViewText(R.id.widget_small_copy_pill, context.getString(R.string.widget_reveal_copied))
                        rv.setViewVisibility(R.id.widget_small_copy_pill, View.VISIBLE)
                    }
                    WidgetRevealSession.FEEDBACK_FAILED -> {
                        rv.setTextViewText(R.id.widget_small_copy_pill, context.getString(R.string.widget_reveal_copy_failed))
                        rv.setViewVisibility(R.id.widget_small_copy_pill, View.VISIBLE)
                    }
                    else -> rv.setViewVisibility(R.id.widget_small_copy_pill, View.GONE)
                }

                val relockPi = WidgetIntents.relockIntent(context, providerClass, appWidgetId)
                val copyPi = WidgetIntents.copyCodeIntent(context, providerClass, appWidgetId)
                rv.setOnClickPendingIntent(R.id.widget_small_who, relockPi)
                rv.setContentDescription(R.id.widget_small_who, context.getString(R.string.widget_reveal_hide_cd))
                rv.setOnClickPendingIntent(R.id.widget_small_stage, copyPi)
                rv.setOnClickPendingIntent(R.id.widget_small_live_code, copyPi)
                rv.setContentDescription(R.id.widget_small_stage, context.getString(R.string.widget_reveal_copy_cd))
            } else {
                rv.setImageViewBitmap(R.id.widget_small_ghost, WidgetGhostBitmaps.getSmallGhostBitmap(context))
                rv.setImageViewBitmap(
                    R.id.widget_small_unlock_btn,
                    WidgetCanvasRenderer.getUnlockIconBitmap(isLarge = false, isLow = false)
                )
                rv.setViewVisibility(R.id.widget_small_ghost, View.VISIBLE)
                rv.setViewVisibility(R.id.widget_small_unlock_btn, View.VISIBLE)
                rv.setViewVisibility(R.id.widget_small_live_code, View.GONE)
                rv.setViewVisibility(R.id.widget_small_copy_pill, View.GONE)

                val revealIntent = WidgetIntents.revealIntent(
                    context = context,
                    mode = WidgetIntents.MODE_SMALL,
                    slotIndex = state.activeSlotIndex,
                    appWidgetId = appWidgetId
                )
                rv.setOnClickPendingIntent(R.id.widget_small_who, revealIntent)
                rv.setOnClickPendingIntent(R.id.widget_small_stage, revealIntent)
                rv.setOnClickPendingIntent(R.id.widget_small_unlock_btn, revealIntent)
                val revealCd = context.getString(R.string.widget_reveal_account_cd, active.issuer)
                rv.setContentDescription(R.id.widget_small_who, revealCd)
                rv.setContentDescription(R.id.widget_small_stage, revealCd)
                rv.setContentDescription(R.id.widget_small_unlock_btn, revealCd)
            }
        }

        return rv
    }
}
