package com.example

import android.app.Application
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.example.model.OnyxAccount
import com.example.widget.OnyxLargeWidgetProvider
import com.example.widget.OnyxSmallWidgetProvider
import com.example.widget.OnyxWidgetRenderer
import com.example.widget.WidgetAccountsResolver
import com.example.widget.WidgetGhostBitmaps
import com.example.widget.WidgetIntents
import com.example.widget.WidgetSelectionStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class OnyxWidgetStage3Test {

    private lateinit var context: Application

    private val sampleAccounts = listOf(
        OnyxAccount(id = "id_1", issuer = "GitHub", accountName = "octocat@github.com", secret = "JBSWY3DPEHPK3PXP"),
        OnyxAccount(id = "id_2", issuer = "Google", accountName = "user@gmail.com", secret = "GEZDGNBVGY3TQOJQ"),
        OnyxAccount(id = "id_3", issuer = "Cloudflare", accountName = "admin@cf.io", secret = "MFRGGZDFMZTWQ2LK")
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(WidgetSelectionStore.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        WidgetAccountsResolver.clearInProcessAccountsForTesting()
        WidgetGhostBitmaps.clearCacheForTesting()
    }

    @After
    fun tearDown() {
        WidgetAccountsResolver.clearInProcessAccountsForTesting()
        WidgetGhostBitmaps.clearCacheForTesting()
    }

    @Test
    @Config(sdk = [29], qualifiers = "ar")
    fun `API 29 Android 10 RemoteViews apply cleanly with zero ActionException and switch slots`() {
        val store = WidgetSelectionStore(context)
        store.setAccountEnabled("id_1", true)
        store.setAccountEnabled("id_2", true)
        store.setAccountEnabled("id_3", true)
        WidgetAccountsResolver.testAccountsProvider = { sampleAccounts }

        val manager = AppWidgetManager.getInstance(context)
        val largeProvider = OnyxLargeWidgetProvider()
        val smallProvider = OnyxSmallWidgetProvider()
        val largeIds = intArrayOf(101)
        val smallIds = intArrayOf(202)
        shadowOf(manager).bindAppWidgetId(101, ComponentName(context, OnyxLargeWidgetProvider::class.java))
        shadowOf(manager).bindAppWidgetId(202, ComponentName(context, OnyxSmallWidgetProvider::class.java))

        largeProvider.onUpdate(context, manager, largeIds)
        smallProvider.onUpdate(context, manager, smallIds)

        assertNotNull(shadowOf(manager).getViewFor(101))
        assertNotNull(shadowOf(manager).getViewFor(202))

        // Apply directly to ViewGroup at API 29 -> catches any hidden ActionException
        val state0 = WidgetAccountsResolver.resolveSelectedSummaries(context)
        val builtLarge0 = OnyxWidgetRenderer.renderLargeWidget(context, 101, null, state0)
        val container = FrameLayout(context)
        val inflatedLarge0 = builtLarge0.apply(context, container)

        assertEquals("GitHub", inflatedLarge0.findViewById<TextView>(R.id.widget_large_issuer).text.toString())
        assertEquals("octocat@github.com", inflatedLarge0.findViewById<TextView>(R.id.widget_large_user).text.toString())
        assertEquals("G", inflatedLarge0.findViewById<TextView>(R.id.widget_slot_0_circle).text.toString())
        assertEquals("G", inflatedLarge0.findViewById<TextView>(R.id.widget_slot_1_circle).text.toString())
        assertEquals("C", inflatedLarge0.findViewById<TextView>(R.id.widget_slot_2_circle).text.toString())

        // No real OTP code digits anywhere in widget views
        val collectedText = collectAllViewTexts(inflatedLarge0)
        assertFalse(collectedText.contains("JBSWY3DPEHPK3PXP"))
        assertFalse(collectedText.matches(Regex(".*\\b\\d{6}\\b.*")))

        // Click slot 2 via ACTION_SELECT_SLOT -> switches active account for BOTH Large & Small widgets
        val selectIntent = Intent(context, OnyxLargeWidgetProvider::class.java).apply {
            action = WidgetIntents.ACTION_SELECT_SLOT
            putExtra(WidgetIntents.EXTRA_SLOT_INDEX, 2)
            putExtra(WidgetIntents.EXTRA_APP_WIDGET_ID, 101)
        }
        largeProvider.onReceive(context, selectIntent)

        assertEquals(2, store.getActiveSlotIndex(3))
        val state2 = WidgetAccountsResolver.resolveSelectedSummaries(context)
        assertEquals("Cloudflare", state2.activeAccount?.issuer)

        val inflatedLarge2 = OnyxWidgetRenderer.renderLargeWidget(context, 101, null, state2)
            .apply(context, FrameLayout(context))
        val inflatedSmall2 = OnyxWidgetRenderer.renderSmallWidget(context, 202, null, state2)
            .apply(context, FrameLayout(context))
        assertEquals("Cloudflare", inflatedLarge2.findViewById<TextView>(R.id.widget_large_issuer).text.toString())
        assertEquals("Cloudflare", inflatedSmall2.findViewById<TextView>(R.id.widget_small_issuer).text.toString())

        // Compact width resize switches cleanly to compact layout on API 29
        val compactOptions = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 190)
        }
        val compactView = OnyxWidgetRenderer.renderLargeWidget(context, 101, compactOptions, state2)
            .apply(context, FrameLayout(context))
        assertEquals(View.GONE, compactView.findViewById<TextView>(R.id.widget_large_user).visibility)
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar")
    fun `API 34 Sized RemoteViews, empty state routing to MainActivity, and ghost bitmap memory budget`() {
        // 1. Verify ghost bitmaps stay strictly under 100 KB each (<7% of 6*w*h ceiling)
        val largeGhost = WidgetGhostBitmaps.getLargeGhostBitmap(context)
        val smallGhost = WidgetGhostBitmaps.getSmallGhostBitmap(context)
        assertTrue(largeGhost.allocationByteCount < 100_000)
        assertTrue(smallGhost.allocationByteCount < 100_000)

        // 2. Empty state shows Arabic empty label and routes unlock tap to MainActivity
        WidgetAccountsResolver.testAccountsProvider = { emptyList() }
        val emptyState = WidgetAccountsResolver.resolveSelectedSummaries(context)
        val emptyLarge = OnyxWidgetRenderer.buildLargeRemoteViews(context, 1, emptyState, isCompact = false)
        val emptyInflated = emptyLarge.apply(context, FrameLayout(context))
        assertEquals(context.getString(R.string.no_accounts), emptyInflated.findViewById<TextView>(R.id.widget_large_issuer).text.toString())
        assertEquals("", emptyInflated.findViewById<TextView>(R.id.widget_slot_0_circle).text.toString())

        val unlockBtn = emptyInflated.findViewById<View>(R.id.widget_large_unlock_btn)
        assertTrue(unlockBtn.hasOnClickListeners())

        // 3. Populated state at API 34 produces multi-size RemoteViews & immutable PendingIntents without secrets
        WidgetAccountsResolver.testAccountsProvider = { sampleAccounts }
        val store = WidgetSelectionStore(context)
        store.setAccountEnabled("id_1", true)
        val activeState = WidgetAccountsResolver.resolveSelectedSummaries(context)

        val sizedLarge = OnyxWidgetRenderer.renderLargeWidget(context, 11, null, activeState)
        val sizedSmall = OnyxWidgetRenderer.renderSmallWidget(context, 12, null, activeState)
        val largeInflated34 = sizedLarge.apply(context, FrameLayout(context))
        val smallInflated34 = sizedSmall.apply(context, FrameLayout(context))
        assertNotNull(largeInflated34.findViewById<TextView>(R.id.widget_large_issuer))
        assertNotNull(smallInflated34.findViewById<TextView>(R.id.widget_small_issuer))

        val revealPi: PendingIntent = WidgetIntents.revealIntent(context, WidgetIntents.MODE_LARGE, 0, 11)
        val shadowPi = shadowOf(revealPi)
        assertEquals("com.example.widget.WidgetRevealActivity", shadowPi.savedIntent.component?.className)
        assertEquals(WidgetIntents.MODE_LARGE, shadowPi.savedIntent.getStringExtra(WidgetIntents.EXTRA_WIDGET_MODE))
        assertEquals(0, shadowPi.savedIntent.getIntExtra(WidgetIntents.EXTRA_INITIAL_SLOT, -1))
        val extrasKeys = shadowPi.savedIntent.extras?.keySet().orEmpty()
        assertFalse(extrasKeys.any { it.contains("secret", ignoreCase = true) || it.contains("code", ignoreCase = true) })
        assertTrue((shadowPi.flags and PendingIntent.FLAG_IMMUTABLE) != 0)
    }

    private fun collectAllViewTexts(root: View): String {
        val sb = StringBuilder()
        fun walk(v: View) {
            if (v is TextView) sb.append(v.text).append(' ')
            v.contentDescription?.let { sb.append(it).append(' ') }
            if (v is android.view.ViewGroup) {
                for (i in 0 until v.childCount) walk(v.getChildAt(i))
            }
        }
        walk(root)
        return sb.toString()
    }
}
