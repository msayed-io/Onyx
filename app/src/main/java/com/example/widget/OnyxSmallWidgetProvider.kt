package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle

/**
 * Onyx Small (1:1) Home Screen Widget provider.
 * Supports locked masked preview and in-widget biometric reveal / copy / relock.
 */
class OnyxSmallWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        OnyxLargeWidgetProvider.handleWidgetAction(context, intent)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val state = WidgetAccountsResolver.resolveSelectedSummaries(context)
        appWidgetIds.forEach { id ->
            val options = runCatching { appWidgetManager.getAppWidgetOptions(id) }.getOrNull()
            val rv = OnyxWidgetRenderer.renderSmallWidget(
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
        val rv = OnyxWidgetRenderer.renderSmallWidget(
            context = context,
            appWidgetId = appWidgetId,
            options = newOptions,
            state = state
        )
        appWidgetManager.updateAppWidget(appWidgetId, rv)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        OnyxLargeWidgetProvider.cleanupIfAllWidgetsRemoved(context)
    }
}
