package com.example.widget

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.annotation.VisibleForTesting
import androidx.fragment.app.FragmentActivity
import com.example.MainActivity
import com.example.R
import com.example.security.BiometricAuthenticator

/**
 * 100% invisible, viewless, FLAG_SECURE biometric gate Activity.
 *
 * Shows ONLY the system [BiometricPrompt] over the home screen with zero visible card,
 * scrim, or overlay UI. Upon biometric verification:
 * - Widget reveal: starts the 30s in-widget [WidgetRevealSession], refreshes widgets in place,
 *   and finishes silently without transition animations.
 * - Quick Tile (`EXTRA_QUICK_TILE_DETAIL = true`): issues a single-use in-process navigation
 *   token to open `MainActivity` directly onto the active widget account's `CodeDetailScreen`.
 */
class WidgetRevealActivity : FragmentActivity() {

    private var isAuthenticating = false
    private var hasTriggeredAuth = false
    private var isQuickTileDetail = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        enforceSecureWindowFlags()
        super.onCreate(savedInstanceState)
        // Intentionally zero setContentView / setContent — only system BiometricPrompt is ever visible.
        isQuickTileDetail = intent?.getBooleanExtra(WidgetIntents.EXTRA_QUICK_TILE_DETAIL, false) == true
    }

    override fun onStart() {
        super.onStart()
        enforceSecureWindowFlags()
        if (!hasTriggeredAuth) {
            hasTriggeredAuth = true
            startBiometricGate()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        isQuickTileDetail = intent.getBooleanExtra(WidgetIntents.EXTRA_QUICK_TILE_DETAIL, false)
        if (!isAuthenticating && !isFinishing) {
            hasTriggeredAuth = true
            startBiometricGate()
        }
    }

    private fun startBiometricGate() {
        val selectedIds = WidgetSelectionStore(this).getSelectedAccountIds()
        if (selectedIds.isEmpty()) {
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
            )
            dismissSilently()
            return
        }

        val testGate = biometricGateForTesting
        if (testGate != null) {
            isAuthenticating = true
            testGate.invoke(
                this,
                getString(R.string.widget_reveal_biometric_title),
                getString(R.string.widget_reveal_biometric_subtitle),
                { onBiometricSucceeded() },
                { onBiometricRejected() }
            )
            return
        }

        if (!BiometricAuthenticator.isAvailable(this)) {
            Toast.makeText(this, getString(R.string.biometric_unavailable), Toast.LENGTH_LONG).show()
            dismissSilently()
            return
        }

        isAuthenticating = true
        BiometricAuthenticator.authenticate(
            activity = this,
            title = getString(R.string.widget_reveal_biometric_title),
            subtitle = getString(R.string.widget_reveal_biometric_subtitle),
            onSuccess = { onBiometricSucceeded() },
            onFailure = { onBiometricRejected() }
        )
    }

    private fun onBiometricSucceeded() {
        isAuthenticating = false
        if (isFinishing || isDestroyed) return
        val (accounts, storedActiveIndex) = WidgetAccountsResolver.loadVerifiedWidgetAccounts(this)
        if (accounts.isEmpty()) {
            dismissSilently()
            return
        }
        val extraSlot = intent?.getIntExtra(WidgetIntents.EXTRA_INITIAL_SLOT, -1) ?: -1
        val targetSlot = if (extraSlot in accounts.indices) extraSlot else storedActiveIndex
        val targetAccount = accounts[targetSlot]

        if (isQuickTileDetail) {
            val token = WidgetRevealSession.issueQuickTileDetailToken(targetAccount.id)
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    putExtra(WidgetIntents.EXTRA_QUICK_TILE_TOKEN, token)
                }
            )
            dismissSilently()
            return
        }

        WidgetSelectionStore(this).setActiveSlotIndex(targetSlot, accounts.size)
        val periodMs = targetAccount.period.coerceAtLeast(1) * 1000L
        val currentStep = WidgetRevealSession.currentNowWallMs() / periodMs
        WidgetRevealSession.startSession(this, initialStep = currentStep)
        WidgetRelockScheduler.onSessionStarted(this)
        OnyxLargeWidgetProvider.refreshAllWidgets(this)
        dismissSilently()
    }

    private fun onBiometricRejected() {
        isAuthenticating = false
        dismissSilently()
    }

    private fun enforceSecureWindowFlags() {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setRecentsScreenshotEnabled(false)
        }
    }

    private fun dismissSilently() {
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    companion object {
        @VisibleForTesting
        internal var biometricGateForTesting: (
            (
                activity: FragmentActivity,
                title: String,
                subtitle: String,
                onSuccess: () -> Unit,
                onFailure: (String) -> Unit
            ) -> Unit
        )? = null
    }
}
