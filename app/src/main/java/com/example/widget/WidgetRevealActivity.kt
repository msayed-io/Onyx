package com.example.widget

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.VisibleForTesting
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.fragment.app.FragmentActivity
import com.example.MainActivity
import com.example.R
import com.example.model.OnyxAccount
import com.example.security.BiometricAuthenticator
import com.example.ui.theme.MyApplicationTheme

/**
 * Translucent, FLAG_SECURE overlay window invoked by widget / quick tile taps.
 *
 * Security invariants:
 * - Zero OTP secrets or codes are loaded or composed before [BiometricAuthenticator] succeeds.
 * - Biometric failure/cancellation finishes silently without ever mounting code views.
 * - Backgrounding (`onPause` while unlocked), scrim tap, header tap, Back, or 30s timeout closes.
 */
class WidgetRevealActivity : FragmentActivity() {

    private var isUnlocked by mutableStateOf(false)
    private var verifiedAccounts by mutableStateOf<List<OnyxAccount>>(emptyList())
    private var initialSlot by mutableIntStateOf(0)
    private var isSmallMode by mutableStateOf(false)
    private var isAuthenticating = false
    private var hasTriggeredAuth = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        enforceSecureWindowFlags()
        super.onCreate(savedInstanceState)

        parseIntentExtras(intent)

        setContent {
            MyApplicationTheme {
                BackHandler {
                    dismissSilently()
                }
                if (isUnlocked && verifiedAccounts.isNotEmpty()) {
                    WidgetRevealOverlay(
                        accounts = verifiedAccounts,
                        initialSlotIndex = initialSlot,
                        isSmallMode = isSmallMode,
                        sourceBounds = intent?.sourceBounds,
                        onSelectSlotPersist = { slotIndex ->
                            WidgetSelectionStore(this).setActiveSlotIndex(slotIndex, verifiedAccounts.size)
                            OnyxLargeWidgetProvider.refreshAllWidgets(this)
                        },
                        onCopyCode = { rawCode ->
                            WidgetClipboardHelper.copySensitiveCode(this, rawCode)
                        },
                        onDismiss = { dismissSilently() }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("widget_reveal_locked_gate")
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        enforceSecureWindowFlags()
        if (!isUnlocked && !hasTriggeredAuth) {
            hasTriggeredAuth = true
            startBiometricGate()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseIntentExtras(intent)
        if (!isUnlocked && !isAuthenticating) {
            hasTriggeredAuth = true
            startBiometricGate()
        }
    }

    override fun onPause() {
        super.onPause()
        // Dismiss immediately if user leaves or backgrounds the reveal overlay after unlocking.
        // Do NOT dismiss while system BiometricPrompt dialog temporarily pauses window focus.
        if (isUnlocked && !isAuthenticating && !isFinishing) {
            dismissSilently()
        }
    }

    private fun parseIntentExtras(intent: Intent?) {
        val mode = intent?.getStringExtra(WidgetIntents.EXTRA_WIDGET_MODE) ?: WidgetIntents.MODE_LARGE
        isSmallMode = mode == WidgetIntents.MODE_SMALL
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
        initialSlot = if (extraSlot in accounts.indices) extraSlot else storedActiveIndex
        verifiedAccounts = accounts
        isUnlocked = true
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
        isUnlocked = false
        verifiedAccounts = emptyList()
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
