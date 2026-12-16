package com.example.widget

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.VisibleForTesting
import com.example.MainActivity
import com.example.R

/**
 * Onyx Android Quick Settings Tile ([TileService]).
 *
 * Security invariants:
 * - Tile label, subtitle, and state NEVER contain OTP digits, secrets, or account metadata.
 * - Clicking opens biometric-gated [WidgetRevealActivity] (when widget accounts are selected)
 *   or [MainActivity] (when empty), using [PendingIntent] on API 34+ (`startActivityAndCollapse`).
 */
class OnyxQuickTileService : TileService() {

    override fun onTileAdded() {
        super.onTileAdded()
        refreshTileState()
    }

    override fun onStartListening() {
        super.onStartListening()
        refreshTileState()
    }

    override fun onClick() {
        super.onClick()
        val launchIntent = buildLaunchIntent(this)
        val launchAction = Runnable { launchAndCollapse(launchIntent) }
        if (isLocked) {
            unlockAndRun(launchAction)
        } else {
            launchAction.run()
        }
    }

    internal fun refreshTileState() {
        val tile = qsTile ?: return
        val state = WidgetAccountsResolver.resolveSelectedSummaries(this)
        val hasWidgetAccounts = state.accounts.isNotEmpty()

        tile.icon = Icon.createWithResource(this, R.drawable.ic_onyx_quick_tile)
        tile.label = getString(R.string.quick_tile_label)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = getString(
                if (hasWidgetAccounts) R.string.quick_tile_subtitle_active
                else R.string.quick_tile_subtitle_empty
            )
        }
        tile.state = if (hasWidgetAccounts) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    private fun launchAndCollapse(intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                TILE_PENDING_INTENT_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val testOverride = startActivityWithPendingIntentOverride
            if (testOverride != null) {
                testOverride.invoke(pi)
            } else {
                startActivityAndCollapse(pi)
            }
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    companion object {
        private const val TILE_PENDING_INTENT_REQUEST_CODE = 60_001

        @VisibleForTesting
        internal var startActivityWithPendingIntentOverride: ((PendingIntent) -> Unit)? = null

        @VisibleForTesting
        internal fun buildLaunchIntent(context: Context): Intent {
            val state = WidgetAccountsResolver.resolveSelectedSummaries(context)
            return if (state.accounts.isNotEmpty()) {
                Intent(context, WidgetRevealActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                    )
                    putExtra(WidgetIntents.EXTRA_WIDGET_MODE, WidgetIntents.MODE_LARGE)
                    putExtra(WidgetIntents.EXTRA_INITIAL_SLOT, state.activeSlotIndex)
                    putExtra(WidgetIntents.EXTRA_QUICK_TILE_DETAIL, true)
                }
            } else {
                Intent(context, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
            }
        }

        fun requestTileSync(context: Context) {
            val appContext = context.applicationContext
            runCatching {
                requestListeningState(
                    appContext,
                    ComponentName(appContext, OnyxQuickTileService::class.java)
                )
            }
        }
    }
}
