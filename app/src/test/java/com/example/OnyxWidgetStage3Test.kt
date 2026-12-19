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
import android.widget.ImageView
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.example.model.OnyxAccount
import com.example.widget.OnyxLargeWidgetProvider
import com.example.widget.OnyxSmallWidgetProvider
import com.example.widget.OnyxWidgetRenderer
import com.example.widget.WidgetAccountsResolver
import com.example.widget.WidgetCanvasRenderer
import com.example.widget.WidgetGhostBitmaps
import com.example.widget.WidgetIntents
import com.example.widget.WidgetRelockScheduler
import com.example.widget.WidgetRevealSession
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
        WidgetRevealSession.resetForTesting(context)
        WidgetRelockScheduler.disableBackgroundSchedulingForTesting = true
        WidgetAccountsResolver.clearInProcessAccountsForTesting()
        WidgetGhostBitmaps.clearCacheForTesting()
        WidgetCanvasRenderer.clearCacheForTesting()
    }

    @After
    fun tearDown() {
        WidgetRevealSession.resetForTesting(context)
        WidgetRelockScheduler.resetForTesting(context)
        WidgetRelockScheduler.disableBackgroundSchedulingForTesting = false
        WidgetAccountsResolver.clearInProcessAccountsForTesting()
        WidgetGhostBitmaps.clearCacheForTesting()
        WidgetCanvasRenderer.clearCacheForTesting()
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

        val state0 = WidgetAccountsResolver.resolveSelectedSummaries(context)
        val builtLarge0 = OnyxWidgetRenderer.renderLargeWidget(context, 101, null, state0)
        val inflatedLarge0 = builtLarge0.apply(context, FrameLayout(context))

        assertEquals("GitHub", inflatedLarge0.findViewById<TextView>(R.id.widget_large_issuer).text.toString())
        assertEquals("octocat@github.com", inflatedLarge0.findViewById<TextView>(R.id.widget_large_user).text.toString())
        assertEquals(View.GONE, inflatedLarge0.findViewById<View>(R.id.widget_large_letter_img).visibility)
        assertNotNull(inflatedLarge0.findViewById<ImageView>(R.id.widget_slot_0_img).drawable)
        assertNotNull(inflatedLarge0.findViewById<ImageView>(R.id.widget_slot_1_img).drawable)
        assertNotNull(inflatedLarge0.findViewById<ImageView>(R.id.widget_slot_2_img).drawable)
        assertTrue(inflatedLarge0.findViewById<View>(R.id.widget_large_who).hasOnClickListeners())
        assertTrue(inflatedLarge0.findViewById<View>(R.id.widget_large_stage).hasOnClickListeners())
        assertTrue(inflatedLarge0.findViewById<View>(R.id.widget_large_unlock_btn).hasOnClickListeners())
        assertEquals(View.GONE, inflatedLarge0.findViewById<View>(R.id.widget_large_live_code).visibility)

        // No real OTP code digits or secrets anywhere in locked widget views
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
        assertNotNull(inflatedSmall2.findViewById<ImageView>(R.id.widget_small_letter_img).drawable)
        assertTrue(inflatedSmall2.findViewById<View>(R.id.widget_small_who).hasOnClickListeners())
        assertTrue(inflatedSmall2.findViewById<View>(R.id.widget_small_stage).hasOnClickListeners())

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
    fun `API 34 Sized RemoteViews, empty 3-dot state, unused slot GONE, and ghost bitmap memory budget`() {
        val largeGhost = WidgetGhostBitmaps.getLargeGhostBitmap(context)
        val smallGhost = WidgetGhostBitmaps.getSmallGhostBitmap(context)
        assertEquals(248, largeGhost.width)
        assertEquals(80, largeGhost.height)
        assertEquals(150, smallGhost.width)
        assertEquals(100, smallGhost.height)
        assertTrue(largeGhost.allocationByteCount < 100_000)
        assertTrue(smallGhost.allocationByteCount < 100_000)

        // Empty state shows Arabic empty label and 3 visible muted placeholder dots
        WidgetAccountsResolver.testAccountsProvider = { emptyList() }
        val emptyState = WidgetAccountsResolver.resolveSelectedSummaries(context)
        val emptyLarge = OnyxWidgetRenderer.buildLargeRemoteViews(context, 1, emptyState, isCompact = false)
        val emptyInflated = emptyLarge.apply(context, FrameLayout(context))
        assertEquals(context.getString(R.string.no_accounts), emptyInflated.findViewById<TextView>(R.id.widget_large_issuer).text.toString())
        assertEquals(View.VISIBLE, emptyInflated.findViewById<View>(R.id.widget_slot_0).visibility)
        assertEquals(View.VISIBLE, emptyInflated.findViewById<View>(R.id.widget_slot_1).visibility)
        assertEquals(View.VISIBLE, emptyInflated.findViewById<View>(R.id.widget_slot_2).visibility)
        assertTrue(emptyInflated.findViewById<View>(R.id.widget_large_unlock_btn).hasOnClickListeners())
        assertTrue(emptyInflated.findViewById<View>(R.id.widget_large_who).hasOnClickListeners())
        assertTrue(emptyInflated.findViewById<View>(R.id.widget_large_stage).hasOnClickListeners())

        // Populated with 1 account -> slot 0 VISIBLE, slots 1 & 2 GONE; immutable PendingIntents without secrets
        WidgetAccountsResolver.testAccountsProvider = { sampleAccounts }
        val store = WidgetSelectionStore(context)
        store.setAccountEnabled("id_1", true)
        val activeState = WidgetAccountsResolver.resolveSelectedSummaries(context)

        val sizedLarge = OnyxWidgetRenderer.renderLargeWidget(context, 11, null, activeState)
        val sizedSmall = OnyxWidgetRenderer.renderSmallWidget(context, 12, null, activeState)
        val largeInflated34 = sizedLarge.apply(context, FrameLayout(context))
        val smallInflated34 = sizedSmall.apply(context, FrameLayout(context))
        assertEquals(View.VISIBLE, largeInflated34.findViewById<View>(R.id.widget_slot_0).visibility)
        assertEquals(View.GONE, largeInflated34.findViewById<View>(R.id.widget_slot_1).visibility)
        assertEquals(View.GONE, largeInflated34.findViewById<View>(R.id.widget_slot_2).visibility)
        assertNotNull(largeInflated34.findViewById<ImageView>(R.id.widget_large_bg).drawable)
        assertNotNull(smallInflated34.findViewById<ImageView>(R.id.widget_small_bg).drawable)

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
