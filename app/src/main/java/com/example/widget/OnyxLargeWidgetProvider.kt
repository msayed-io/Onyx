package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.example.crypto.TotpGenerator

/**
 * Onyx Large (350:170) Home Screen Widget provider.
 * Event-driven when locked (`updatePeriodMillis = 0`), with in-widget biometric reveal
 * (max 30s) and immediate relock/copy/slot actions.
 */
class OnyxLargeWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        handleWidgetAction(context, intent)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val state = WidgetAccountsResolver.resolveSelectedSummaries(context)
        appWidgetIds.forEach { id ->
            val options = runCatching { appWidgetManager.getAppWidgetOptions(id) }.getOrNull()
            val rv = OnyxWidgetRenderer.renderLargeWidget(
                context = context,
                appWidgetId = id,
                options = options,
                state = state
            )
            appWidgetManager.updateAppWidget(id, rv)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        val state = WidgetAccountsResolver.resolveSelectedSummaries(context)
        val rv = OnyxWidgetRenderer.renderLargeWidget(
            context = context,
            appWidgetId = appWidgetId,
            options = newOptions,
            state = state
        )
        appWidgetManager.updateAppWidget(appWidgetId, rv)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cleanupIfAllWidgetsRemoved(context)
    }

    companion object {
        internal fun handleWidgetAction(context: Context, intent: Intent) {
            when (intent.action) {
                WidgetIntents.ACTION_SELECT_SLOT -> {
                    val slotIndex = intent.getIntExtra(WidgetIntents.EXTRA_SLOT_INDEX, -1)
                    if (slotIndex in 0 until WidgetSelectionStore.MAX_WIDGET_ACCOUNTS) {
                        val state = WidgetAccountsResolver.resolveSelectedSummaries(context)
                        if (slotIndex < state.accounts.size) {
                            // Switching slots updates active index without resetting/extending 30s reveal deadline or born
                            WidgetSelectionStore(context).setActiveSlotIndex(slotIndex, state.accounts.size)
                            refreshAllWidgets(context)
                        }
                    }
                }
                WidgetIntents.ACTION_COPY_CODE -> {
                    if (!WidgetRevealSession.isSessionActive(context)) {
                        WidgetRelockScheduler.relockAndRefresh(context)
                        return
                    }
                    val (accounts, activeIndex) = WidgetAccountsResolver.loadVerifiedWidgetAccounts(context)
                    val activeAccount = accounts.getOrNull(activeIndex)
                    if (activeAccount == null) {
                        WidgetRelockScheduler.relockAndRefresh(context)
                        return
                    }
                    val nowSec = WidgetRevealSession.currentNowWallMs() / 1000L
                    val code = TotpGenerator.generateCodeForAccountOrNull(
                        account = activeAccount,
                        timeSeconds = nowSec
                    )
                    val copied = !code.isNullOrBlank() && WidgetClipboardHelper.copySensitiveCode(context, code)
                    WidgetRevealSession.setCopyFeedback(
                        context = context,
                        status = if (copied) WidgetRevealSession.FEEDBACK_COPIED else WidgetRevealSession.FEEDBACK_FAILED
                    )
                    WidgetRelockScheduler.onCopyFeedbackSet(context)
                    refreshAllWidgets(context)
                }
                WidgetIntents.ACTION_RELOCK -> {
                    WidgetRelockScheduler.relockAndRefresh(context)
                }
            }
        }

        internal fun cleanupIfAllWidgetsRemoved(context: Context) {
            val appContext = context.applicationContext
            val manager = runCatching { AppWidgetManager.getInstance(appContext) }.getOrNull() ?: return
            val largeCount = runCatching {
                manager.getAppWidgetIds(ComponentName(appContext, OnyxLargeWidgetProvider::class.java)).size
            }.getOrDefault(0)
            val smallCount = runCatching {
                manager.getAppWidgetIds(ComponentName(appContext, OnyxSmallWidgetProvider::class.java)).size
            }.getOrDefault(0)
            if (largeCount == 0 && smallCount == 0) {
                WidgetRelockScheduler.relockAndRefresh(appContext)
            }
        }

        fun refreshAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = runCatching { AppWidgetManager.getInstance(appContext) }.getOrNull() ?: return
            val state = WidgetAccountsResolver.resolveSelectedSummaries(appContext)

            val largeIds = runCatching {
                manager.getAppWidgetIds(ComponentName(appContext, OnyxLargeWidgetProvider::class.java))
            }.getOrDefault(intArrayOf())
            largeIds.forEach { id ->
                val options = runCatching { manager.getAppWidgetOptions(id) }.getOrNull()
                val rv = OnyxWidgetRenderer.renderLargeWidget(appContext, id, options, state)
                manager.updateAppWidget(id, rv)
            }

            val smallIds = runCatching {
                manager.getAppWidgetIds(ComponentName(appContext, OnyxSmallWidgetProvider::class.java))
            }.getOrDefault(intArrayOf())
            smallIds.forEach { id ->
                val options = runCatching { manager.getAppWidgetOptions(id) }.getOrNull()
                val rv = OnyxWidgetRenderer.renderSmallWidget(appContext, id, options, state)
                manager.updateAppWidget(id, rv)
            }
        }
    }
}
