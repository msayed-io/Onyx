package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.example.R
import kotlin.math.roundToInt

/**
 * Builds API 24–36 compatible [RemoteViews] for Onyx Large (4x2) and Small (2x2) widgets.
 *
 * Uses zero reflection methods blocked on Android 10 (API 29) such as `setAlpha` or `setScaleX`;
 * active vs inactive slot states use background drawables, text alpha, text size, and box padding.
 */
object OnyxWidgetRenderer {

    private data class SlotViews(
        val slotId: Int,
        val boxId: Int,
        val circleId: Int
    )

    private val LARGE_SLOTS = arrayOf(
        SlotViews(R.id.widget_slot_0, R.id.widget_slot_0_box, R.id.widget_slot_0_circle),
        SlotViews(R.id.widget_slot_1, R.id.widget_slot_1_box, R.id.widget_slot_1_circle),
        SlotViews(R.id.widget_slot_2, R.id.widget_slot_2_box, R.id.widget_slot_2_circle)
    )

    private val ACTIVE_CIRCLE_DRAWABLES = intArrayOf(
        R.drawable.widget_circle_0_active,
        R.drawable.widget_circle_1_active,
        R.drawable.widget_circle_2_active,
        R.drawable.widget_circle_3_active,
        R.drawable.widget_circle_4_active,
        R.drawable.widget_circle_5_active
    )

    private val INACTIVE_CIRCLE_DRAWABLES = intArrayOf(
        R.drawable.widget_circle_0_inactive,
        R.drawable.widget_circle_1_inactive,
        R.drawable.widget_circle_2_inactive,
        R.drawable.widget_circle_3_inactive,
        R.drawable.widget_circle_4_inactive,
        R.drawable.widget_circle_5_inactive
    )

    private val ACCENT_COLOR_TO_INDEX = mapOf(
        0xFFDA5A16.toInt() to 0,
        0xFF2563EB.toInt() to 1,
        0xFF16A34A.toInt() to 2,
        0xFF9333EA.toInt() to 3,
        0xFFDB2777.toInt() to 4,
        0xFF0891B2.toInt() to 5
    )

    private const val LARGE_COMPACT_MIN_WIDTH_DP = 230
    private const val SMALL_COMPACT_MIN_DIM_DP = 145

    fun renderLargeWidget(
        context: Context,
        appWidgetId: Int,
        options: Bundle?,
        state: WidgetResolvedState,
        providerClass: Class<*> = OnyxLargeWidgetProvider::class.java
    ): RemoteViews {
        val compact = lazy {
            buildLargeRemoteViews(
                context = context,
                appWidgetId = appWidgetId,
                state = state,
                isCompact = true,
                providerClass = providerClass
            )
        }
        val standard = lazy {
            buildLargeRemoteViews(
                context = context,
                appWidgetId = appWidgetId,
                state = state,
                isCompact = false,
                providerClass = providerClass
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return RemoteViews(
                mapOf(
                    SizeF(180f, 110f) to compact.value,
                    SizeF(250f, 110f) to standard.value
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
        state: WidgetResolvedState
    ): RemoteViews {
        val compact = lazy {
            buildSmallRemoteViews(
                context = context,
                appWidgetId = appWidgetId,
                state = state,
                isCompact = true
            )
        }
        val standard = lazy {
            buildSmallRemoteViews(
                context = context,
                appWidgetId = appWidgetId,
                state = state,
                isCompact = false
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

    internal fun buildLargeRemoteViews(
        context: Context,
        appWidgetId: Int,
        state: WidgetResolvedState,
        isCompact: Boolean,
        providerClass: Class<*> = OnyxLargeWidgetProvider::class.java
    ): RemoteViews {
        val layoutId = if (isCompact) R.layout.onyx_widget_large_compact else R.layout.onyx_widget_large
        val rv = RemoteViews(context.packageName, layoutId)
        val active = state.activeAccount

        rv.setImageViewBitmap(R.id.widget_large_ghost, WidgetGhostBitmaps.getLargeGhostBitmap(context))

        if (active == null) {
            rv.setTextViewText(R.id.widget_large_letter, "")
            rv.setTextViewText(R.id.widget_large_issuer, context.getString(R.string.no_accounts))
            rv.setTextViewText(R.id.widget_large_user, "")
            rv.setViewVisibility(R.id.widget_large_user, View.GONE)

            val emptyIntent = WidgetIntents.openAppIntent(context, appWidgetId, WidgetIntents.MODE_LARGE)
            rv.setOnClickPendingIntent(R.id.widget_large_main, emptyIntent)
            rv.setOnClickPendingIntent(R.id.widget_large_unlock_btn, emptyIntent)
            val emptyCd = context.getString(R.string.widget_empty_open_cd)
            rv.setContentDescription(R.id.widget_large_main, emptyCd)
            rv.setContentDescription(R.id.widget_large_unlock_btn, emptyCd)
        } else {
            rv.setTextViewText(R.id.widget_large_letter, active.badgeLetter)
            rv.setTextViewText(R.id.widget_large_issuer, active.issuer)
            if (!isCompact && active.accountName.isNotBlank()) {
                rv.setTextViewText(R.id.widget_large_user, active.accountName)
                rv.setViewVisibility(R.id.widget_large_user, View.VISIBLE)
            } else {
                rv.setTextViewText(R.id.widget_large_user, "")
                rv.setViewVisibility(R.id.widget_large_user, View.GONE)
            }

            val revealIntent = WidgetIntents.revealIntent(
                context = context,
                mode = WidgetIntents.MODE_LARGE,
                slotIndex = state.activeSlotIndex,
                appWidgetId = appWidgetId
            )
            rv.setOnClickPendingIntent(R.id.widget_large_main, revealIntent)
            rv.setOnClickPendingIntent(R.id.widget_large_unlock_btn, revealIntent)
            val revealCd = context.getString(R.string.widget_reveal_account_cd, active.issuer)
            rv.setContentDescription(R.id.widget_large_main, revealCd)
            rv.setContentDescription(R.id.widget_large_unlock_btn, revealCd)
        }

        val inactivePadPx = dpToPx(context, if (isCompact) 2f else 3f)
        val activePadPx = dpToPx(context, if (isCompact) 0f else 1f)
        val activeSp = if (isCompact) 13f else 14.5f
        val inactiveSp = if (isCompact) 11.5f else 13f

        for (slotIndex in LARGE_SLOTS.indices) {
            val slot = LARGE_SLOTS[slotIndex]
            val slotAccount = state.accounts.getOrNull(slotIndex)
            if (slotAccount == null) {
                rv.setInt(slot.circleId, "setBackgroundResource", R.drawable.widget_circle_muted)
                rv.setTextViewText(slot.circleId, "")
                rv.setViewPadding(slot.boxId, inactivePadPx, inactivePadPx, inactivePadPx, inactivePadPx)
                rv.setContentDescription(slot.slotId, null)
                rv.setOnClickPendingIntent(slot.slotId, null)
            } else {
                val isActiveSlot = slotIndex == state.activeSlotIndex
                val paletteIdx = ACCENT_COLOR_TO_INDEX[slotAccount.accentColorArgb] ?: 0
                val bgRes = if (isActiveSlot) {
                    ACTIVE_CIRCLE_DRAWABLES[paletteIdx]
                } else {
                    INACTIVE_CIRCLE_DRAWABLES[paletteIdx]
                }
                val pad = if (isActiveSlot) activePadPx else inactivePadPx
                rv.setInt(slot.circleId, "setBackgroundResource", bgRes)
                rv.setTextViewText(slot.circleId, slotAccount.circleInitial)
                rv.setTextColor(
                    slot.circleId,
                    if (isActiveSlot) 0xFFFFFFFF.toInt() else 0x6BFFFFFF
                )
                rv.setTextViewTextSize(
                    slot.circleId,
                    TypedValue.COMPLEX_UNIT_SP,
                    if (isActiveSlot) activeSp else inactiveSp
                )
                rv.setViewPadding(slot.boxId, pad, pad, pad, pad)
                rv.setContentDescription(
                    slot.slotId,
                    context.getString(R.string.widget_slot_select_cd, slotAccount.issuer)
                )
                rv.setOnClickPendingIntent(
                    slot.slotId,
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
        isCompact: Boolean
    ): RemoteViews {
        val layoutId = if (isCompact) R.layout.onyx_widget_small_compact else R.layout.onyx_widget_small
        val rv = RemoteViews(context.packageName, layoutId)
        val active = state.activeAccount

        rv.setImageViewBitmap(R.id.widget_small_ghost, WidgetGhostBitmaps.getSmallGhostBitmap(context))

        if (active == null) {
            rv.setTextViewText(R.id.widget_small_letter, "")
            rv.setTextViewText(R.id.widget_small_issuer, context.getString(R.string.no_accounts))
            val emptyIntent = WidgetIntents.openAppIntent(context, appWidgetId, WidgetIntents.MODE_SMALL)
            rv.setOnClickPendingIntent(R.id.widget_small_main, emptyIntent)
            rv.setOnClickPendingIntent(R.id.widget_small_unlock_btn, emptyIntent)
            val emptyCd = context.getString(R.string.widget_empty_open_cd)
            rv.setContentDescription(R.id.widget_small_main, emptyCd)
            rv.setContentDescription(R.id.widget_small_unlock_btn, emptyCd)
        } else {
            rv.setTextViewText(R.id.widget_small_letter, active.badgeLetter)
            rv.setTextViewText(R.id.widget_small_issuer, active.issuer)
            val revealIntent = WidgetIntents.revealIntent(
                context = context,
                mode = WidgetIntents.MODE_SMALL,
                slotIndex = state.activeSlotIndex,
                appWidgetId = appWidgetId
            )
            rv.setOnClickPendingIntent(R.id.widget_small_main, revealIntent)
            rv.setOnClickPendingIntent(R.id.widget_small_unlock_btn, revealIntent)
            val revealCd = context.getString(R.string.widget_reveal_account_cd, active.issuer)
            rv.setContentDescription(R.id.widget_small_main, revealCd)
            rv.setContentDescription(R.id.widget_small_unlock_btn, revealCd)
        }

        return rv
    }

    private fun dpToPx(context: Context, dp: Float): Int =
        (dp * context.resources.displayMetrics.density).roundToInt()
}
