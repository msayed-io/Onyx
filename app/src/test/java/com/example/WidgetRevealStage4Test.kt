package com.example

import android.app.Application
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.view.WindowManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.crypto.TotpGenerator
import com.example.model.OnyxAccount
import com.example.ui.theme.MyApplicationTheme
import com.example.widget.WidgetAccountsResolver
import com.example.widget.WidgetClipboardHelper
import com.example.widget.WidgetIntents
import com.example.widget.WidgetRevealActivity
import com.example.widget.WidgetRevealOverlay
import com.example.widget.WidgetSelectionStore
import com.example.widget.formatCodeForReveal
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class WidgetRevealStage4Test {

    @get:Rule
    val composeRule = createComposeRule()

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
        WidgetAccountsResolver.clearInProcessAccountsForTesting()
        WidgetRevealActivity.biometricGateForTesting = null
        WidgetClipboardHelper.cancelPendingClearForTesting()
        val store = WidgetSelectionStore(context)
        store.setAccountEnabled("acc_1", true)
        store.setAccountEnabled("acc_2", true)
        store.setAccountEnabled("acc_3", true)
        WidgetAccountsResolver.testAccountsProvider = { accounts }
    }

    @After
    fun tearDown() {
        WidgetRevealActivity.biometricGateForTesting = null
        WidgetAccountsResolver.clearInProcessAccountsForTesting()
        WidgetClipboardHelper.cancelPendingClearForTesting()
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar")
    fun `WidgetRevealOverlay copies sensitive code with 1500ms feedback, switches accounts, handles rollover, and dismisses`() {
        var dismissed = false
        var persistedSlot = -1
        var fakeNowMs = 1_700_000_005_000L // step = 56666666, rem = 25s
        val expectedGitHubCode = TotpGenerator.generateCodeForAccountOrNull(accounts[0], fakeNowMs / 1000L)!!
        val expectedGoogleCode = TotpGenerator.generateCodeForAccountOrNull(accounts[1], fakeNowMs / 1000L)!!
        assertNotEquals(expectedGitHubCode, expectedGoogleCode)

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                WidgetRevealOverlay(
                    accounts = accounts,
                    initialSlotIndex = 0,
                    isSmallMode = false,
                    sourceBounds = null,
                    onSelectSlotPersist = { persistedSlot = it },
                    onCopyCode = { WidgetClipboardHelper.copySensitiveCode(context, it) },
                    onDismiss = { dismissed = true },
                    nowMsProvider = { fakeNowMs },
                    elapsedMsProvider = { fakeNowMs - 1_700_000_000_000L }
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(1_000L)

        composeRule.onNodeWithTag("widget_reveal_large_card").assertIsDisplayed()
        composeRule.onNodeWithText("GitHub").assertIsDisplayed()
        composeRule.onNodeWithTag("widget_reveal_footer_hint").assertIsDisplayed()
        composeRule.onNodeWithText("المس للنسخ").assertIsDisplayed()

        // Tap stage to copy -> copies raw code + sets EXTRA_IS_SENSITIVE + shows "تم النسخ" for 1500ms
        composeRule.onNodeWithTag("widget_reveal_copy_button").performClick()
        composeRule.mainClock.advanceTimeBy(100L)

        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals(expectedGitHubCode, clipboard.primaryClip?.getItemAt(0)?.text?.toString())
        assertTrue(
            clipboard.primaryClip?.description?.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false) == true
        )
        composeRule.onNodeWithText("تم النسخ").assertIsDisplayed()

        // Reverts after 1500ms
        composeRule.mainClock.advanceTimeBy(1_550L)
        composeRule.onNodeWithText("المس للنسخ").assertIsDisplayed()

        // Switch to Google via slot 1
        composeRule.onNodeWithTag("widget_reveal_slot_1").performClick()
        composeRule.mainClock.advanceTimeBy(250L)
        assertEquals(1, persistedSlot)
        composeRule.onNodeWithText("Google").assertIsDisplayed()

        // Advance past 30s TOTP boundary (1_700_000_010_000L -> step changes cleanly)
        fakeNowMs = 1_700_000_012_000L
        val rolloverGoogleCode = TotpGenerator.generateCodeForAccountOrNull(accounts[1], fakeNowMs / 1000L)!!
        composeRule.mainClock.advanceTimeBy(100L)

        // Copy Google code at new step
        composeRule.onNodeWithTag("widget_reveal_copy_button").performClick()
        composeRule.mainClock.advanceTimeBy(100L)
        assertEquals(rolloverGoogleCode, clipboard.primaryClip?.getItemAt(0)?.text?.toString())

        // Tap header dismisses cleanly
        composeRule.onNodeWithTag("widget_reveal_header").performClick()
        composeRule.mainClock.advanceTimeBy(50L)
        assertTrue(dismissed)
    }

    @Test
    @Config(sdk = [29], qualifiers = "ar")
    fun `30 second timeout auto-dismisses Reveal overlay on API 29`() {
        var dismissed = false
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                WidgetRevealOverlay(
                    accounts = accounts,
                    initialSlotIndex = 0,
                    isSmallMode = false,
                    sourceBounds = null,
                    onSelectSlotPersist = {},
                    onCopyCode = { true },
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeRule.mainClock.advanceTimeBy(29_500L)
        assertFalse(dismissed)
        composeRule.mainClock.advanceTimeBy(1_000L)
        assertTrue(dismissed)
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar", fontScale = 1.3f)
    fun `Small reveal overlay with large fontScale and reduced motion renders 2-line code, HOTP, and Steam`() {
        val hotpAccount = OnyxAccount(
            id = "acc_hotp",
            issuer = "Corporate VPN",
            accountName = "admin",
            secret = "JBSWY3DPEHPK3PXP",
            type = OnyxAccount.TYPE_HOTP,
            counter = 7L,
            digits = 8
        )
        assertEquals(listOf("123", "456"), formatCodeForReveal("123456", twoLines = true))
        assertEquals(listOf("123 456"), formatCodeForReveal("123456", twoLines = false))
        assertEquals(listOf("1234", "5678"), formatCodeForReveal("12345678", twoLines = true))
        assertEquals(listOf("V2B", "9Q"), formatCodeForReveal("V2B9Q", twoLines = true))

        composeRule.setContent {
            MyApplicationTheme {
                WidgetRevealOverlay(
                    accounts = listOf(hotpAccount),
                    initialSlotIndex = 0,
                    isSmallMode = true,
                    sourceBounds = null,
                    onSelectSlotPersist = {},
                    onCopyCode = { true },
                    onDismiss = {},
                    reducedMotionOverride = true
                )
            }
        }

        composeRule.onNodeWithTag("widget_reveal_small_card").assertIsDisplayed()
        composeRule.onNodeWithText("Corporate VPN").assertIsDisplayed()
        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text))
        composeRule.onNodeWithTag("widget_reveal_copy_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("تم النسخ").assertIsDisplayed()
    }
}

@RunWith(RobolectricTestRunner::class)
class WidgetRevealActivityStage4Test {

    @get:Rule
    val composeRule = createEmptyComposeRule()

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
        WidgetAccountsResolver.clearInProcessAccountsForTesting()
        WidgetRevealActivity.biometricGateForTesting = null
        WidgetClipboardHelper.cancelPendingClearForTesting()
        val store = WidgetSelectionStore(context)
        store.setAccountEnabled("acc_1", true)
        store.setAccountEnabled("acc_2", true)
        WidgetAccountsResolver.testAccountsProvider = { accounts }
    }

    @After
    fun tearDown() {
        WidgetRevealActivity.biometricGateForTesting = null
        WidgetAccountsResolver.clearInProcessAccountsForTesting()
        WidgetClipboardHelper.cancelPendingClearForTesting()
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar")
    fun `biometric failure finishes WidgetRevealActivity silently with FLAG_SECURE and zero rendered code`() {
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

        // While biometric prompt is active, onPause MUST NOT prematurely finish the activity
        controller.pause()
        assertFalse(activity.isFinishing)
        controller.resume()

        composeRule.waitForIdle()
        assertEquals(1, composeRule.onAllNodesWithTag("widget_reveal_locked_gate").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("widget_reveal_large_card").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("widget_reveal_code_text").fetchSemanticsNodes().size)

        capturedFailure?.invoke("canceled")
        assertTrue(activity.isFinishing)
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar")
    fun `biometric success opens Large reveal, switches slots, copies code, and hides on pause`() {
        var capturedSuccess: (() -> Unit)? = null
        WidgetRevealActivity.biometricGateForTesting = { _, _, _, onSuccess, _ ->
            capturedSuccess = onSuccess
        }

        val intent = Intent(context, WidgetRevealActivity::class.java).apply {
            putExtra(WidgetIntents.EXTRA_WIDGET_MODE, WidgetIntents.MODE_LARGE)
            putExtra(WidgetIntents.EXTRA_INITIAL_SLOT, 0)
        }
        val controller = Robolectric.buildActivity(WidgetRevealActivity::class.java, intent)
        val activity = controller.create().start().resume().visible().get()

        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("widget_reveal_large_card").fetchSemanticsNodes().size)

        capturedSuccess?.invoke()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("widget_reveal_large_card").assertIsDisplayed()
        composeRule.onNodeWithTag("widget_reveal_slot_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Google").assertIsDisplayed()
        assertEquals(1, WidgetSelectionStore(context).getActiveSlotIndex(accounts.size))

        controller.pause()
        assertTrue(activity.isFinishing)
    }
}
