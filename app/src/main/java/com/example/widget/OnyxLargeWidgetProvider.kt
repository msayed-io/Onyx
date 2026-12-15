package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle

/**
 * Onyx Large (4x2) Home Screen Widget provider.
 * Event-driven only (`updatePeriodMillis = 0`), renders strictly protected masked preview.
 */
class OnyxLargeWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == WidgetIntents.ACTION_SELECT_SLOT) {
            val slotIndex = intent.getIntExtra(WidgetIntents.EXTRA_SLOT_INDEX, -1)
            if (slotIndex in 0 until WidgetSelectionStore.MAX_WIDGET_ACCOUNTS) {
                val state = WidgetAccountsResolver.resolveSelectedSummaries(context)
                if (slotIndex < state.accounts.size) {
                    WidgetSelectionStore(context).setActiveSlotIndex(slotIndex, state.accounts.size)
                    refreshAllWidgets(context)
                }
            }
        }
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

    companion object {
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
