package com.example.widget

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import com.example.R

/**
 * One-shot API 33+ helper that asks SystemUI to let the user pin the Onyx Quick Settings tile
 * when they select their first widget account. Never repeats once shown.
 */
object WidgetTilePrompter {

    fun maybePromptAddTile(
        context: Context,
        store: WidgetSelectionStore = WidgetSelectionStore(context)
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (store.hasShownTilePrompt()) return
        store.markTilePromptShown()

        val appContext = context.applicationContext
        runCatching {
            val sbm = appContext.getSystemService(StatusBarManager::class.java) ?: return@runCatching
            sbm.requestAddTileService(
                ComponentName(appContext, OnyxQuickTileService::class.java),
                appContext.getString(R.string.quick_tile_label),
                Icon.createWithResource(appContext, R.drawable.ic_onyx_quick_tile),
                appContext.mainExecutor
            ) { /* User response handled silently by SystemUI */ }
        }
    }
}
