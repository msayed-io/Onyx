package com.example.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Handles process-death alarm relock and package replacement cleanup without any background polling.
 */
class WidgetRelockReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            WidgetIntents.ACTION_RELOCK,
            Intent.ACTION_SCREEN_OFF,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                WidgetRelockScheduler.relockAndRefresh(context)
            }
        }
    }
}
