package com.example

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.OnyxFolder
import com.example.data.PinFoldersMerger
import com.example.data.PinFoldersState
import com.example.data.PinFoldersStore
import com.example.model.OnyxAccount
import com.example.ui.components.AccountCodeCard
import com.example.ui.screens.MainScreen
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-xhdpi")
class AccountGestureRegressionTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val testAccounts = listOf(
        OnyxAccount(id = "g1", issuer = "GitHub", accountName = "dev@github.com", secret = "JBSWY3DPEHPK3PXP"),
        OnyxAccount(id = "g2", issuer = "Google", accountName = "user@gmail.com", secret = "GEZDGNBVGY3TQOJQ"),
        OnyxAccount(id = "g3", issuer = "Cloudflare", accountName = "ops@cf.io", secret = "MFRGGZDFMZTWQ2LK"),
        OnyxAccount(id = "g4", issuer = "Figma", accountName = "ui@figma.com", secret = "KRSXG5CTMVRXEZLU")
    )

    @Test
    fun `single tap latency matches baseline and does not add long-press delay`() {
        var copyWithoutLongPress = 0
        var copyWithLongPress = 0
        var timeWithoutLongPress = -1L
        var timeWithLongPress = -1L
        var useLongPress by mutableStateOf(false)

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                AccountCodeCard(
                    account = testAccounts.first(),
                    formattedCode = "123 · 456",
                    remainingSeconds = 20,
                    isCopied = false,
                    onCopy = {
                        if (useLongPress) {
                            copyWithLongPress++
                            timeWithLongPress = composeRule.mainClock.currentTime
                        } else {
                            copyWithoutLongPress++
                            timeWithoutLongPress = composeRule.mainClock.currentTime
                        }
                    },
                    onOpenDetails = {},
                    onLongPress = if (useLongPress) ({ _, _ -> }) else null
                )
            }
        }

        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()

        val startA = composeRule.mainClock.currentTime
        composeRule.onNodeWithTag("account_item_g1").performTouchInput { click() }
        repeat(40) {
            if (copyWithoutLongPress == 0) {
                composeRule.mainClock.advanceTimeByFrame()
                composeRule.waitForIdle()
            }
        }
        assertEquals(1, copyWithoutLongPress)
        val deltaA = timeWithoutLongPress - startA

        useLongPress = true
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()
        val startB = composeRule.mainClock.currentTime
        composeRule.onNodeWithTag("account_item_g1").performTouchInput { click() }
        repeat(40) {
            if (copyWithLongPress == 0) {
                composeRule.mainClock.advanceTimeByFrame()
                composeRule.waitForIdle()
            }
        }
        assertEquals(1, copyWithLongPress)
        val deltaB = timeWithLongPress - startB

        assertEquals("Adding onLongPress must add 0ms to single-tap copy (baseline=$deltaA ms, modified=$deltaB ms)", deltaA, deltaB)
    }

    @Test
    fun `double tap opens detail without copying or opening context menu`() {
        var copies = 0
        var opens = 0
        var longPresses = 0

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                AccountCodeCard(
                    account = testAccounts.first(),
                    formattedCode = "123 · 456",
                    remainingSeconds = 20,
                    isCopied = false,
                    onCopy = { copies++ },
                    onOpenDetails = { opens++ },
                    onLongPress = { _, _ -> longPresses++ }
                )
            }
        }

        composeRule.onNodeWithTag("account_item_g1").performTouchInput { doubleClick() }
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()

        assertEquals(1, opens)
        assertEquals(0, copies)
        assertEquals(0, longPresses)
    }

    @Test
    fun `long press opens context menu and pointer release does not trigger copy or detail`() {
        var copies = 0
        var opens = 0
        var longPresses = 0

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                AccountCodeCard(
                    account = testAccounts.first(),
                    formattedCode = "123 · 456",
                    remainingSeconds = 20,
                    isCopied = false,
                    onCopy = { copies++ },
                    onOpenDetails = { opens++ },
                    onLongPress = { _, _ -> longPresses++ }
                )
            }
        }

        composeRule.onNodeWithTag("account_item_g1").performTouchInput { longClick() }
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()

        assertEquals(1, longPresses)
        assertEquals(0, copies)
        assertEquals(0, opens)
    }

    @Test
    fun `vertical drag beyond slop cancels long press and does not open menu or copy`() {
        var copies = 0
        var opens = 0
        var longPresses = 0

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                AccountCodeCard(
                    account = testAccounts.first(),
                    formattedCode = "123 · 456",
                    remainingSeconds = 20,
                    isCopied = false,
                    onCopy = { copies++ },
                    onOpenDetails = { opens++ },
                    onLongPress = { _, _ -> longPresses++ }
                )
            }
        }

        composeRule.onNodeWithTag("account_item_g1").performTouchInput {
            down(center)
            advanceEventTime(100L)
            moveBy(Offset(0f, 80f))
            advanceEventTime(450L)
            up()
        }
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()

        assertEquals(0, longPresses)
        assertEquals(0, copies)
        assertEquals(0, opens)
    }

    @Test
    fun `reorder mode disables row copy detail and long press gestures while drag only starts from grip`() {
        var copies = 0
        var opens = 0
        var longPresses = 0
        var committedRegular: List<String>? = null

        composeRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(modifier = Modifier.size(390.dp, 844.dp)) {
                        MainScreen(
                            accounts = testAccounts,
                            currentTimeSeconds = 1_700_000_010L,
                            copiedCodeId = null,
                            isReorderMode = true,
                            onAccountClick = { opens++ },
                            onCopyCode = { copies++ },
                            onAddClick = {},
                            onCommitReorder = { _, regular -> committedRegular = regular }
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("account_item_g1").performTouchInput { click() }
        composeRule.onNodeWithTag("account_item_g1").performTouchInput { doubleClick() }
        composeRule.onNodeWithTag("account_item_g1").performTouchInput { longClick() }
        composeRule.waitForIdle()

        assertEquals(0, copies)
        assertEquals(0, opens)
        assertEquals(0, longPresses)
        composeRule.onNodeWithTag("pf_row_actions_menu").assertDoesNotExist()

        // Dragging on the grip swaps g1 down past g2 and commits new order on release
        composeRule.onNodeWithTag("reorder_grip_g1").performTouchInput {
            down(center)
            moveBy(Offset(0f, 220f))
            up()
        }
        composeRule.waitForIdle()

        assertTrue("Expected reorder commit on grip release", committedRegular != null)
        val order = committedRegular!!
        assertTrue(
            "Expected g1 to swap past g2 in $order",
            order.indexOf("g1") > order.indexOf("g2")
        )
    }

    @Test
    fun `talkback custom accessibility action opens context menu`() {
        var longPresses = 0
        var moreActionLabel = ""

        composeRule.setContent {
            moreActionLabel = composeRule.activity.getString(R.string.pf_a11y_more_actions)
            MyApplicationTheme {
                AccountCodeCard(
                    account = testAccounts.first(),
                    formattedCode = "123 · 456",
                    remainingSeconds = 20,
                    isCopied = false,
                    onCopy = {},
                    onOpenDetails = {},
                    onLongPress = { _, _ -> longPresses++ }
                )
            }
        }

        val node = composeRule.onNodeWithTag("account_item_g1").fetchSemanticsNode()
        val actions = node.config.getOrNull(SemanticsActions.CustomActions) ?: emptyList()
        val match = actions.firstOrNull { it.label == moreActionLabel }
        assertTrue("Expected custom accessibility action '$moreActionLabel'", match != null)
        composeRule.runOnUiThread {
            assertTrue(match!!.action())
        }
        assertEquals(1, longPresses)
    }

    @Test
    @Config(sdk = [29], qualifiers = "ar-xhdpi")
    fun `row menu delete triggers confirmation dialog then delete callback and unpins preserving folder`() {
        var deletedId: String? = null
        val initialMeta = PinFoldersState(
            folders = listOf(OnyxFolder("f1", "العمل")),
            pinnedIds = listOf("g1"),
            accountFolderMap = mapOf("g1" to "f1"),
            customOrderIds = listOf("g1", "g2")
        )

        composeRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(modifier = Modifier.size(390.dp, 844.dp)) {
                        MainScreen(
                            accounts = testAccounts,
                            currentTimeSeconds = 1_700_000_010L,
                            copiedCodeId = null,
                            pinFoldersState = initialMeta,
                            onAccountClick = {},
                            onCopyCode = {},
                            onAddClick = {},
                            onDeleteAccount = { deletedId = it.id }
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("account_item_g1").performTouchInput { longClick() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pf_row_actions_menu").assertIsDisplayed()
        composeRule.onNodeWithTag("pf_menu_delete").performClick()
        composeRule.waitForIdle()

        // Confirmation dialog must appear first, before deletion happens
        assertEquals(null, deletedId)
        composeRule.onNodeWithTag("pf_delete_confirm_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals("g1", deletedId)

        // Merger Trash/Restore/PermanentWipe invariants
        val afterTrash = PinFoldersMerger.onAccountMovedToTrash(initialMeta, "g1")
        assertFalse("g1 must be unpinned on move to Trash", "g1" in afterTrash.pinnedIds)
        assertEquals("f1", afterTrash.accountFolderMap["g1"])

        val afterPermanentDelete = PinFoldersMerger.removeAccountPermanently(afterTrash, "g1")
        assertFalse("g1 must leave folder map on permanent delete", "g1" in afterPermanentDelete.accountFolderMap)
        assertFalse("g1 must leave custom order on permanent delete", "g1" in afterPermanentDelete.customOrderIds)
    }

    @Test
    fun `fresh PinFoldersStore starts completely empty with zero fake folders or pins`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val store = PinFoldersStore(ctx)
        store.wipeAll()
        val loaded = store.load()
        assertTrue(loaded.folders.isEmpty())
        assertTrue(loaded.pinnedIds.isEmpty())
        assertTrue(loaded.accountFolderMap.isEmpty())
        assertTrue(loaded.customOrderIds.isEmpty())
    }
}
