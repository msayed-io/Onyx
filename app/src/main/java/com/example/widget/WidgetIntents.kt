package com.example.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.MainActivity

/**
 * Constructs immutable [PendingIntent]s for Onyx home screen widgets.
 *
 * Security invariant: extras never include OTP secrets, cryptographic keys, or codes.
 */
object WidgetIntents {

    const val ACTION_SELECT_SLOT = "com.example.widget.ACTION_SELECT_SLOT"
    const val EXTRA_SLOT_INDEX = "extra_slot_index"
    const val EXTRA_APP_WIDGET_ID = "extra_app_widget_id"
    const val EXTRA_WIDGET_MODE = "extra_widget_mode"
    const val EXTRA_INITIAL_SLOT = "extra_initial_slot"

    const val MODE_LARGE = "LARGE"
    const val MODE_SMALL = "SMALL"

    fun revealIntent(
        context: Context,
        mode: String,
        slotIndex: Int,
        appWidgetId: Int
    ): PendingIntent {
        val intent = Intent(context, WidgetRevealActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            )
            putExtra(EXTRA_WIDGET_MODE, mode)
            putExtra(EXTRA_INITIAL_SLOT, slotIndex.coerceIn(0, WidgetSelectionStore.MAX_WIDGET_ACCOUNTS - 1))
        }
        val modeSeed = if (mode == MODE_SMALL) 10_000 else 20_000
        val requestCode = modeSeed + (appWidgetId and 0x0FFF) * 8 + slotIndex
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun openAppIntent(
        context: Context,
        appWidgetId: Int,
        mode: String
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val modeSeed = if (mode == MODE_SMALL) 30_000 else 40_000
        return PendingIntent.getActivity(
            context,
            modeSeed + (appWidgetId and 0x0FFF),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun selectSlotIntent(
        context: Context,
        providerClass: Class<*>,
        appWidgetId: Int,
        slotIndex: Int
    ): PendingIntent {
        val intent = Intent(context, providerClass).apply {
            action = ACTION_SELECT_SLOT
            putExtra(EXTRA_APP_WIDGET_ID, appWidgetId)
            putExtra(EXTRA_SLOT_INDEX, slotIndex)
        }
        val requestCode = 50_000 + (appWidgetId and 0x0FFF) * 8 + slotIndex
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
