package com.example

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.example.crypto.TotpGenerator
import com.example.model.OnyxAccount
import com.example.widget.OnyxLargeWidgetProvider
import com.example.widget.OnyxSmallWidgetProvider
import com.example.widget.OnyxWidgetRenderer
import com.example.widget.WidgetAccountsResolver
import com.example.widget.WidgetCanvasRenderer
import com.example.widget.WidgetClipboardHelper
import com.example.widget.WidgetIntents
import com.example.widget.WidgetRelockScheduler
import com.example.widget.WidgetRevealActivity
import com.example.widget.WidgetRevealSession
import com.example.widget.WidgetSelectionStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class WidgetRevealStage4Test {

    private lateinit var context: Application

    private val accounts = listOf(
        OnyxAccount(id = "acc_1", issuer = "GitHub", accountName = "dev@git.io", secret = "JBSWY3DPEHPK3PXP"),
        OnyxAccount(id = "acc_2", issuer = "Google", accountName = "user@gmail.com", secret = "GEZDGNBVGY3TQOJQ"),
        OnyxAccount(
            id = "acc_3",
            issuer = "Steam",
            accountName = "gamer",
            secret = "KRSXG5CTMVRXEZLU",
            type = OnyxAccount.TYPE_STEAM,
            digits = 5
        )
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(WidgetSelectionStore.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        WidgetRevealSession.resetForTesting(context)
        WidgetRelockScheduler.disableBackgroundSchedulingForTesting = true
        WidgetAccountsResolver.clearInProcessAccountsForTesting()
        WidgetRevealActivity.biometricGateForTesting = null
        WidgetClipboardHelper.cancelPendingClearForTesting()
        WidgetCanvasRenderer.clearCacheForTesting()
        val store = WidgetSelectionStore(context)
        store.setAccountEnabled("acc_1", true)
        store.setAccountEnabled("acc_2", true)
        store.setAccountEnabled("acc_3", true)
        WidgetAccountsResolver.testAccountsProvider = { accounts }
    }

    @After
    fun tearDown() {
        WidgetRevealActivity.biometricGateForTesting = null
        WidgetRevealSession.resetForTesting(context)
        WidgetRelockScheduler.resetForTesting(context)
        WidgetRelockScheduler.disableBackgroundSchedulingForTesting = false
        WidgetAccountsResolver.clearInProcessAccountsForTesting()
        WidgetClipboardHelper.cancelPendingClearForTesting()
        WidgetCanvasRenderer.clearCacheForTesting()
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar")
    fun `WidgetRevealActivity is viewless with FLAG_SECURE and biometric failure keeps widget locked`() {
        var capturedFailure: ((String) -> Unit)? = null
        WidgetRevealActivity.biometricGateForTesting = { _, _, _, _, onFailure ->
            capturedFailure = onFailure
        }

        val intent = Intent(context, WidgetRevealActivity::class.java).apply {
            putExtra(WidgetIntents.EXTRA_WIDGET_MODE, WidgetIntents.MODE_LARGE)
            putExtra(WidgetIntents.EXTRA_INITIAL_SLOT, 0)
        }
        val controller = Robolectric.buildActivity(WidgetRevealActivity::class.java, intent)
        val activity = controller.create().start().resume().visible().get()

        val flags = activity.window.attributes.flags
        assertTrue((flags and WindowManager.LayoutParams.FLAG_SECURE) != 0)

        // Zero content views: only system BiometricPrompt is ever shown
        val contentGroup = activity.findViewById<ViewGroup>(android.R.id.content)
        assertEquals(0, contentGroup.childCount)

        // onPause during system BiometricPrompt does not cancel authentication
        controller.pause()
        assertFalse(activity.isFinishing)
        controller.resume()

        assertFalse(WidgetRevealSession.isSessionActive(context))

        capturedFailure?.invoke("canceled")
        assertTrue(activity.isFinishing)
        assertFalse(WidgetRevealSession.isSessionActive(context))
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar")
    fun `biometric success reveals code inside RemoteViews, copies OTP with 1500ms revert, switches slot without extending deadline, and relocks`() {
        var fakeWallMs = 1_700_000_015_000L // step = 56666667, rem = 25s
        var fakeElapsedMs = 100_000L
        WidgetRevealSession.nowWallMsProvider = { fakeWallMs }
        WidgetRevealSession.nowElapsedMsProvider = { fakeElapsedMs }

        val manager = AppWidgetManager.getInstance(context)
        shadowOf(manager).bindAppWidgetId(101, ComponentName(context, OnyxLargeWidgetProvider::class.java))
        shadowOf(manager).bindAppWidgetId(202, ComponentName(context, OnyxSmallWidgetProvider::class.java))

        var capturedSuccess: (() -> Unit)? = null
        WidgetRevealActivity.biometricGateForTesting = { _, _, _, onSuccess, _ ->
            capturedSuccess = onSuccess
        }

        val revealIntent = Intent(context, WidgetRevealActivity::class.java).apply {
            putExtra(WidgetIntents.EXTRA_WIDGET_MODE, WidgetIntents.MODE_LARGE)
            putExtra(WidgetIntents.EXTRA_INITIAL_SLOT, 0)
        }
        val controller = Robolectric.buildActivity(WidgetRevealActivity::class.java, revealIntent)
        val activity = controller.create().start().resume().visible().get()

        capturedSuccess?.invoke()
        assertTrue(activity.isFinishing)
        assertTrue(WidgetRevealSession.isSessionActive(context))

        val initialDeadline = WidgetRevealSession.getOpenUntilElapsedMs(context)
        val initialBorn = WidgetRevealSession.getBornElapsedMs(context, fakeWallMs / 30_000L)
        assertEquals(130_000L, initialDeadline)
        assertEquals(100_000L, initialBorn)

        // Verify code renders directly inside Large & Small RemoteViews (zero floating card, zero digits in contentDescription/TextView)
        val state0 = WidgetAccountsResolver.resolveSelectedSummaries(context)
        val largeOpen0 = OnyxWidgetRenderer.renderLargeWidget(context, 101, null, state0)
            .apply(context, FrameLayout(context))
        assertEquals(View.GONE, largeOpen0.findViewById<View>(R.id.widget_large_unlock_btn).visibility)
        assertEquals(View.GONE, largeOpen0.findViewById<View>(R.id.widget_large_ghost).visibility)
        assertEquals(View.VISIBLE, largeOpen0.findViewById<View>(R.id.widget_large_live_code).visibility)
        assertNotNull(largeOpen0.findViewById<ImageView>(R.id.widget_large_live_code).drawable)
        assertEquals(View.VISIBLE, largeOpen0.findViewById<View>(R.id.widget_large_footer_live).visibility)
        assertEquals("المس للنسخ", largeOpen0.findViewById<TextView>(R.id.widget_large_footer_hint).text.toString())
        assertEquals("25s", largeOpen0.findViewById<TextView>(R.id.widget_large_footer_sec).text.toString())

        val expectedGitHubCode = TotpGenerator.generateCodeForAccountOrNull(accounts[0], fakeWallMs / 1000L)!!
        val expectedGoogleCode = TotpGenerator.generateCodeForAccountOrNull(accounts[1], fakeWallMs / 1000L)!!
        assertNotEquals(expectedGitHubCode, expectedGoogleCode)
        assertFalse(collectAllViewTexts(largeOpen0).contains(expectedGitHubCode))

        // Tap stage to copy -> sets sensitive clipboard + shows "تم النسخ" -> reverts after 1500ms without extending deadline
        val largeProvider = OnyxLargeWidgetProvider()
        largeProvider.onReceive(
            context,
            Intent(context, OnyxLargeWidgetProvider::class.java).apply {
                action = WidgetIntents.ACTION_COPY_CODE
                putExtra(WidgetIntents.EXTRA_APP_WIDGET_ID, 101)
            }
        )
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals(expectedGitHubCode, clipboard.primaryClip?.getItemAt(0)?.text?.toString())
        assertTrue(clipboard.primaryClip?.description?.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false) == true)

        val largeCopied = OnyxWidgetRenderer.renderLargeWidget(context, 101, null, state0)
            .apply(context, FrameLayout(context))
        assertEquals("تم النسخ", largeCopied.findViewById<TextView>(R.id.widget_large_footer_hint).text.toString())
        assertEquals(initialDeadline, WidgetRevealSession.getOpenUntilElapsedMs(context))

        fakeElapsedMs += 1_550L
        fakeWallMs += 1_550L
        val largeReverted = OnyxWidgetRenderer.renderLargeWidget(context, 101, null, state0)
            .apply(context, FrameLayout(context))
        assertEquals("المس للنسخ", largeReverted.findViewById<TextView>(R.id.widget_large_footer_hint).text.toString())

        // Switch slot -> selects Google, keeps deadline and born intact, copies Google code
        largeProvider.onReceive(
            context,
            Intent(context, OnyxLargeWidgetProvider::class.java).apply {
                action = WidgetIntents.ACTION_SELECT_SLOT
                putExtra(WidgetIntents.EXTRA_SLOT_INDEX, 1)
                putExtra(WidgetIntents.EXTRA_APP_WIDGET_ID, 101)
            }
        )
        assertEquals(1, WidgetSelectionStore(context).getActiveSlotIndex(3))
        assertEquals(initialDeadline, WidgetRevealSession.getOpenUntilElapsedMs(context))
        assertEquals(initialBorn, WidgetRevealSession.getBornElapsedMs(context, fakeWallMs / 30_000L))

        largeProvider.onReceive(
            context,
            Intent(context, OnyxLargeWidgetProvider::class.java).apply {
                action = WidgetIntents.ACTION_COPY_CODE
                putExtra(WidgetIntents.EXTRA_APP_WIDGET_ID, 101)
            }
        )
        assertEquals(expectedGoogleCode, clipboard.primaryClip?.getItemAt(0)?.text?.toString())

        // Tap .who header (ACTION_RELOCK) -> immediately ends session & locks both widgets
        largeProvider.onReceive(
            context,
            Intent(context, OnyxLargeWidgetProvider::class.java).apply {
                action = WidgetIntents.ACTION_RELOCK
                putExtra(WidgetIntents.EXTRA_APP_WIDGET_ID, 101)
            }
        )
        assertFalse(WidgetRevealSession.isSessionActive(context))
        val lockedAgain = OnyxWidgetRenderer.renderLargeWidget(
            context, 101, null, WidgetAccountsResolver.resolveSelectedSummaries(context)
        ).apply(context, FrameLayout(context))
        assertEquals(View.VISIBLE, lockedAgain.findViewById<View>(R.id.widget_large_unlock_btn).visibility)
        assertEquals(View.GONE, lockedAgain.findViewById<View>(R.id.widget_large_live_code).visibility)
    }

    @Test
    @Config(sdk = [29], qualifiers = "ar")
    fun `API 29 enforces 30s timeout, boot change relock, TOTP rollover refill, and Small 2-line copy pill`() {
        var fakeWallMs = 1_700_000_008_000L // rem = 22s
        var fakeElapsedMs = 50_000L
        var fakeBootCount = 3
        WidgetRevealSession.nowWallMsProvider = { fakeWallMs }
        WidgetRevealSession.nowElapsedMsProvider = { fakeElapsedMs }
        WidgetRevealSession.bootCountProvider = { fakeBootCount }

        assertEquals(listOf("123", "456"), WidgetCanvasRenderer.formatCodeLines("123456", 6, twoLines = true))
        assertEquals(listOf("123 456"), WidgetCanvasRenderer.formatCodeLines("123456", 6, twoLines = false))
        assertEquals(listOf("1234", "5678"), WidgetCanvasRenderer.formatCodeLines("12345678", 8, twoLines = true))
        assertEquals(listOf("V2B", "9Q"), WidgetCanvasRenderer.formatCodeLines("V2B9Q", 5, twoLines = true))

        WidgetRevealSession.startSession(context, initialStep = fakeWallMs / 30_000L)
        assertTrue(WidgetRevealSession.isSessionActive(context))

        // Small widget shows live code without copy pill initially, then shows pill for 1.5s when copied
        val state = WidgetAccountsResolver.resolveSelectedSummaries(context)
        val smallOpen = OnyxWidgetRenderer.renderSmallWidget(context, 202, null, state)
            .apply(context, FrameLayout(context))
        assertEquals(View.VISIBLE, smallOpen.findViewById<View>(R.id.widget_small_live_code).visibility)
        assertEquals(View.GONE, smallOpen.findViewById<View>(R.id.widget_small_copy_pill).visibility)

        OnyxSmallWidgetProvider().onReceive(
            context,
            Intent(context, OnyxSmallWidgetProvider::class.java).apply {
                action = WidgetIntents.ACTION_COPY_CODE
                putExtra(WidgetIntents.EXTRA_APP_WIDGET_ID, 202)
            }
        )
        val smallCopied = OnyxWidgetRenderer.renderSmallWidget(context, 202, null, state)
            .apply(context, FrameLayout(context))
        assertEquals(View.VISIBLE, smallCopied.findViewById<View>(R.id.widget_small_copy_pill).visibility)
        assertEquals("تم النسخ", smallCopied.findViewById<TextView>(R.id.widget_small_copy_pill).text.toString())

        // Rollover across TOTP 30s boundary (at 1_700_000_010_000L -> step + 1) updates bornElapsedMs
        fakeWallMs = 1_700_000_012_000L
        fakeElapsedMs = 54_000L
        val rolloverBorn = WidgetRevealSession.getBornElapsedMs(context, fakeWallMs / 30_000L)
        assertEquals(54_000L, rolloverBorn)

        // Reaching 30s deadline automatically relocks
        fakeElapsedMs = 80_000L
        assertFalse(WidgetRevealSession.isSessionActive(context))

        // Device reboot (BOOT_COUNT mismatch) also automatically invalidates session even before wall expiry
        fakeElapsedMs = 10_000L
        fakeWallMs = 1_700_000_012_000L
        WidgetRevealSession.startSession(context, initialStep = fakeWallMs / 30_000L)
        assertTrue(WidgetRevealSession.isSessionActive(context))
        fakeBootCount = 4
        assertFalse(WidgetRevealSession.isSessionActive(context))
    }

    private fun collectAllViewTexts(root: View): String {
        val sb = StringBuilder()
        fun walk(v: View) {
            if (v is TextView) sb.append(v.text).append(' ')
            v.contentDescription?.let { sb.append(it).append(' ') }
            if (v is ViewGroup) {
                for (i in 0 until v.childCount) walk(v.getChildAt(i))
            }
        }
        walk(root)
        return sb.toString()
    }
}
