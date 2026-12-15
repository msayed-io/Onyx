package com.example

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.model.OnyxAccount
import com.example.ui.screens.CodeDetailScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.OnyxViewModel
import com.example.widget.WidgetAccountsResolver
import com.example.widget.WidgetSelectionStore
import com.example.widget.WidgetUpdateDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WidgetSelectionStage2Test {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Application

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(WidgetSelectionStore.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        WidgetAccountsResolver.clearInProcessAccountsForTesting()
        WidgetUpdateDispatcher.onDispatchForTesting = null
    }

    @After
    fun tearDown() {
        WidgetAccountsResolver.clearInProcessAccountsForTesting()
        WidgetUpdateDispatcher.onDispatchForTesting = null
    }

    @Test
    fun `WidgetSelectionStore preserves up to 3 IDs enforces cap and stores zero secrets`() {
        val prefs = context.getSharedPreferences("test_widget_store_isolated", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val store = WidgetSelectionStore(context, prefs)

        assertTrue(store.setAccountEnabled("acc_1", true) is WidgetSelectionStore.ToggleResult.Updated)
        assertTrue(store.setAccountEnabled("acc_2", true) is WidgetSelectionStore.ToggleResult.Updated)
        assertTrue(store.setAccountEnabled("acc_3", true) is WidgetSelectionStore.ToggleResult.Updated)
        assertEquals(listOf("acc_1", "acc_2", "acc_3"), store.getSelectedAccountIds())

        // 4th account must NOT be saved
        val capResult = store.setAccountEnabled("acc_4", true)
        assertTrue(capResult is WidgetSelectionStore.ToggleResult.CapacityReached)
        assertEquals(listOf("acc_1", "acc_2", "acc_3"), store.getSelectedAccountIds())

        // Removing middle item shifts active slot safely and allows adding another
        store.setActiveSlotIndex(1, 3)
        store.setAccountEnabled("acc_2", false)
        assertEquals(listOf("acc_1", "acc_3"), store.getSelectedAccountIds())
        assertTrue(store.setAccountEnabled("acc_4", true) is WidgetSelectionStore.ToggleResult.Updated)
        assertEquals(listOf("acc_1", "acc_3", "acc_4"), store.getSelectedAccountIds())

        // Verify stored SharedPreferences contain strictly IDs/slot/flag (no secret/digits/otp keys)
        val rawMap = prefs.all
        val serialized = rawMap.values.joinToString("|")
        assertFalse(serialized.contains("JBSWY3DPEHPK3PXP"))
        assertFalse(serialized.contains("secret", ignoreCase = true))
        assertFalse(serialized.contains("code", ignoreCase = true))
    }

    @Test
    fun `OnyxViewModel enforces 3 account widget limit emits message and syncs on delete or wipe`() {
        var dispatchCount = 0
        WidgetUpdateDispatcher.onDispatchForTesting = { dispatchCount++ }

        val vm = OnyxViewModel(context)
        assertNull(vm.addAccount("GitHub", "u1@git.io", "JBSWY3DPEHPK3PXP"))
        // Ensure distinct timestamp IDs cleanly by using deterministic clock-distinct or slight pause if needed
        Thread.sleep(2)
        assertNull(vm.addAccount("Google", "u2@g.com", "GEZDGNBVGY3TQOJQ"))
        Thread.sleep(2)
        assertNull(vm.addAccount("Cloudflare", "u3@cf.io", "MFRGGZDFMZTWQ2LK"))
        Thread.sleep(2)
        assertNull(vm.addAccount("Proton", "u4@pm.me", "ORSXG5DJNZTXK3LP"))

        val ids = vm.accounts.value.map { it.id }
        assertEquals(4, ids.size)

        assertTrue(vm.setAccountInWidget(ids[0], true))
        assertTrue(vm.setAccountInWidget(ids[1], true))
        assertTrue(vm.setAccountInWidget(ids[2], true))
        assertEquals(listOf(ids[0], ids[1], ids[2]), vm.widgetSelectedAccountIds.value)

        val beforeFourthDispatches = dispatchCount
        // 4th must fail with exact toast message and NOT alter selected IDs
        assertFalse(vm.setAccountInWidget(ids[3], true))
        assertEquals(listOf(ids[0], ids[1], ids[2]), vm.widgetSelectedAccountIds.value)
        assertEquals(context.getString(R.string.widget_limit_reached_toast), vm.userMessage.value)

        // Delete one of the widget accounts -> auto-removed from widget and dispatches update
        vm.clearUserMessage()
        vm.deleteAccount(ids[1])
        assertEquals(listOf(ids[0], ids[2]), vm.widgetSelectedAccountIds.value)
        assertTrue(dispatchCount > beforeFourthDispatches)

        // Resolver drops secrets & projects selected accounts in order
        val resolved = WidgetAccountsResolver.resolveSelectedSummaries(context)
        assertEquals(listOf(ids[0], ids[2]), resolved.accounts.map { it.id })

        // Clear all wipes widget selection too
        vm.clearAllAccounts()
        assertTrue(vm.widgetSelectedAccountIds.value.isEmpty())
    }

    @Test
    @Config(qualifiers = "ar")
    fun `CodeDetailScreen displays Arabic widget toggle only when not trashed`() {
        val account = OnyxAccount(
            id = "acc_widget_ui",
            issuer = "GitHub",
            accountName = "dev@git.io",
            secret = "JBSWY3DPEHPK3PXP"
        )
        var inWidget by mutableStateOf(false)
        var isTrashed by mutableStateOf(false)

        composeRule.setContent {
            MyApplicationTheme {
                CodeDetailScreen(
                    account = account,
                    currentTimeSeconds = 1_700_000_000L,
                    isCopied = false,
                    onBack = {},
                    onCopy = {},
                    onEdit = {},
                    onDelete = {},
                    isInWidget = inWidget,
                    onToggleWidget = { inWidget = it },
                    isTrashed = isTrashed
                )
            }
        }

        composeRule.onNodeWithText("إظهار هذا الحساب في الودجت").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("detail_widget_switch").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(inWidget)

        // Switch to Trash mode -> toggle row must disappear completely
        isTrashed = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detail_widget_toggle_card").assertDoesNotExist()
        composeRule.onNodeWithTag("detail_widget_switch").assertDoesNotExist()
    }
}
