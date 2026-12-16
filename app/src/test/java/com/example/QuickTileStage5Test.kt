package com.example

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.test.core.app.ApplicationProvider
import com.example.model.OnyxAccount
import com.example.security.SecurityPreferences
import com.example.widget.OnyxQuickTileService
import com.example.widget.WidgetAccountsResolver
import com.example.widget.WidgetIntents
import com.example.widget.WidgetRelockScheduler
import com.example.widget.WidgetRevealActivity
import com.example.widget.WidgetRevealSession
import com.example.widget.WidgetSelectionStore
import com.example.widget.WidgetTilePrompter
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class QuickTileStage5Test {

    private lateinit var context: Application

    private val accounts = listOf(
        OnyxAccount(id = "acc_1", issuer = "GitHub", accountName = "dev@git.io", secret = "JBSWY3DPEHPK3PXP"),
        OnyxAccount(id = "acc_2", issuer = "Google", accountName = "user@gmail.com", secret = "GEZDGNBVGY3TQOJQ")
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(WidgetSelectionStore.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        SecurityPreferences(context).apply {
            isFirstLaunch = false
            biometricEnabled = true
        }
        WidgetRevealSession.resetForTesting(context)
        WidgetRelockScheduler.disableBackgroundSchedulingForTesting = true
        WidgetRevealActivity.biometricGateForTesting = null
        WidgetAccountsResolver.clearInProcessAccountsForTesting()
        WidgetAccountsResolver.testAccountsProvider = { accounts }
    }

    @After
    fun tearDown() {
        OnyxQuickTileService.startActivityWithPendingIntentOverride = null
        WidgetRevealActivity.biometricGateForTesting = null
        WidgetRevealSession.resetForTesting(context)
        WidgetRelockScheduler.resetForTesting(context)
        WidgetRelockScheduler.disableBackgroundSchedulingForTesting = false
        WidgetAccountsResolver.clearInProcessAccountsForTesting()
    }

    @Test
    @Config(sdk = [29], qualifiers = "ar")
    fun `API 29 tile sets inactive when empty, active with accounts, never exposes secrets, and sets detail routing flag`() {
        val service = Robolectric.setupService(OnyxQuickTileService::class.java)
        val tile = service.qsTile
        assertNotNull(tile)

        service.onStartListening()
        assertEquals(Tile.STATE_INACTIVE, tile.state)
        assertEquals("رموز التحقق", tile.label.toString())
        assertEquals("فتح Onyx", tile.subtitle.toString())
        assertFalse(tile.label.toString().contains("GitHub"))
        assertFalse(tile.label.toString().any { it.isDigit() })

        val emptyIntent = OnyxQuickTileService.buildLaunchIntent(context)
        assertEquals(MainActivity::class.java.name, emptyIntent.component?.className)

        service.onClick()
        val launchedEmpty = shadowOf(context).nextStartedActivity
        assertNotNull(launchedEmpty)
        assertEquals(MainActivity::class.java.name, launchedEmpty.component?.className)

        val store = WidgetSelectionStore(context)
        store.setAccountEnabled("acc_1", true)
        store.setAccountEnabled("acc_2", true)
        store.setActiveSlotIndex(1, 2)

        service.onStartListening()
        assertEquals(Tile.STATE_ACTIVE, tile.state)
        assertEquals("رموز التحقق", tile.label.toString())
        assertEquals("المس للكشف", tile.subtitle.toString())
        assertFalse(tile.label.toString().contains("Google"))
        assertFalse(tile.subtitle.toString().any { it.isDigit() })

        service.onClick()
        val launchedReveal = shadowOf(context).nextStartedActivity
        assertNotNull(launchedReveal)
        assertEquals(WidgetRevealActivity::class.java.name, launchedReveal.component?.className)
        assertEquals(WidgetIntents.MODE_LARGE, launchedReveal.getStringExtra(WidgetIntents.EXTRA_WIDGET_MODE))
        assertEquals(1, launchedReveal.getIntExtra(WidgetIntents.EXTRA_INITIAL_SLOT, -1))
        assertTrue(launchedReveal.getBooleanExtra(WidgetIntents.EXTRA_QUICK_TILE_DETAIL, false))
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar")
    fun `API 34 tile uses PendingIntent startActivityAndCollapse, registers in manifest, and opens CodeDetail after biometric verification only`() {
        val store = WidgetSelectionStore(context)
        store.setAccountEnabled("acc_1", true)
        store.setAccountEnabled("acc_2", true)
        store.setActiveSlotIndex(1, 2)

        var capturedPendingIntent: android.app.PendingIntent? = null
        OnyxQuickTileService.startActivityWithPendingIntentOverride = { pi ->
            capturedPendingIntent = pi
        }

        val service = Robolectric.setupService(OnyxQuickTileService::class.java)
        val tile = service.qsTile
        assertNotNull(tile)

        service.onTileAdded()
        assertEquals(Tile.STATE_ACTIVE, tile.state)

        service.onClick()
        assertNotNull(capturedPendingIntent)
        val wrappedIntent = shadowOf(capturedPendingIntent).savedIntent
        assertEquals(WidgetRevealActivity::class.java.name, wrappedIntent.component?.className)
        assertTrue(wrappedIntent.getBooleanExtra(WidgetIntents.EXTRA_QUICK_TILE_DETAIL, false))
        assertTrue(shadowOf(capturedPendingIntent).isImmutable)

        // Verify WidgetRevealActivity with biometric success launches MainActivity with single-use token -> CodeDetail("acc_2")
        var capturedSuccess: (() -> Unit)? = null
        WidgetRevealActivity.biometricGateForTesting = { _, _, _, onSuccess, _ ->
            capturedSuccess = onSuccess
        }
        val revealController = Robolectric.buildActivity(WidgetRevealActivity::class.java, wrappedIntent)
        val revealActivity = revealController.create().start().resume().visible().get()
        capturedSuccess?.invoke()
        assertTrue(revealActivity.isFinishing)

        val detailLaunch = shadowOf(revealActivity).nextStartedActivity
        assertNotNull(detailLaunch)
        assertEquals(MainActivity::class.java.name, detailLaunch.component?.className)
        val token = detailLaunch.getStringExtra(WidgetIntents.EXTRA_QUICK_TILE_TOKEN)
        assertNotNull(token)

        // Valid single-use token navigates past LockScreen to CodeDetail("acc_2"), then rejects replay
        val consumedId = WidgetRevealSession.consumeQuickTileDetailToken(token)
        assertEquals("acc_2", consumedId)
        assertNull(WidgetRevealSession.consumeQuickTileDetailToken(token))

        // Forged token never grants access
        assertNull(WidgetRevealSession.consumeQuickTileDetailToken("forged_token"))
        val spoofedIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(WidgetIntents.EXTRA_QUICK_TILE_TOKEN, "forged_token")
        }
        val mainController = Robolectric.buildActivity(MainActivity::class.java, spoofedIntent)
        val mainActivity = mainController.create().start().resume().get()
        assertFalse(mainActivity.intent.hasExtra(WidgetIntents.EXTRA_QUICK_TILE_TOKEN))

        assertFalse(store.hasShownTilePrompt())
        WidgetTilePrompter.maybePromptAddTile(context, store)
        assertTrue(store.hasShownTilePrompt())

        val pm = context.packageManager
        val info = pm.getServiceInfo(
            ComponentName(context, OnyxQuickTileService::class.java),
            PackageManager.GET_META_DATA
        )
        assertEquals("android.permission.BIND_QUICK_SETTINGS_TILE", info.permission)
        assertTrue(info.exported)

        val qsResolve = pm.queryIntentServices(
            Intent(TileService.ACTION_QS_TILE).setPackage(context.packageName),
            0
        )
        assertTrue(qsResolve.any { it.serviceInfo.name == OnyxQuickTileService::class.java.name })
    }
}
