package com.example.widget

import android.content.Context
import androidx.annotation.VisibleForTesting

/**
 * Event-driven widget refresh dispatcher. Never schedules background timers or alarms.
 */
object WidgetUpdateDispatcher {

    @VisibleForTesting
    internal var onDispatchForTesting: ((Context) -> Unit)? = null

    fun requestWidgetSync(context: Context) {
        val appContext = context.applicationContext
        onDispatchForTesting?.invoke(appContext)
        OnyxLargeWidgetProvider.refreshAllWidgets(appContext)
        OnyxQuickTileService.requestTileSync(appContext)
    }
}
