package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle

/**
 * Onyx Small (2x2) Home Screen Widget provider.
 * Displays active selected account header + blurred 2-line ghost + padlock trigger.
 */
class OnyxSmallWidgetProvider : AppWidgetProvider() {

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
}
