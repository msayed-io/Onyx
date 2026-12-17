package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.example.model.OnyxAccount
import com.example.ui.screens.AddFirstCodeScreen
import com.example.ui.screens.CodeDetailScreen
import com.example.ui.screens.EmptyStateScreen
import com.example.ui.screens.LicensesScreen
import com.example.ui.screens.MainScreen
import com.example.ui.screens.ManualEntryScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TotpExplanationScreen
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class ProgressiveTopBlurTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleAccounts = (1..12).map { i ->
        OnyxAccount(
            id = "acc_blur_$i",
            issuer = "Service $i",
            accountName = "user$i@example.com",
            secret = "JBSWY3DPEHPK3PXP",
            algorithm = "SHA-1",
            digits = 6,
            period = 30
        )
    }

    @Test
    @Config(sdk = [29])
    fun `api29 main screen scrolls and top capsule receives click`() {
        var searchClicked = false
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                MainScreen(
                    accounts = sampleAccounts,
                    currentTimeSeconds = 100L,
                    copiedCodeId = null,
                    onAccountClick = {},
                    onCopyCode = {},
                    onSearchClick = { searchClicked = true },
                    onAddClick = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithText("Service 1").performTouchInput { swipeUp() }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithTag("pf_search_toggle_button").assertIsDisplayed().performClick()
        assertTrue(searchClicked)
    }

    @Test
    @Config(sdk = [34])
    fun `api34 main screen scrolls and top capsule receives click`() {
        var searchClicked = false
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                MainScreen(
                    accounts = sampleAccounts,
                    currentTimeSeconds = 100L,
                    copiedCodeId = null,
                    onAccountClick = {},
                    onCopyCode = {},
                    onSearchClick = { searchClicked = true },
                    onAddClick = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithText("Service 1").performTouchInput { swipeUp() }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithTag("pf_search_toggle_button").assertIsDisplayed().performClick()
        assertTrue(searchClicked)
    }

    @Test
    @Config(sdk = [29])
    fun `api29 all top-capsule screens render and capsule actions work`() {
        var step by mutableIntStateOf(0)
        var detailBack = false
        var searchCancel = false
        var manualCancel = false
        var licensesBack = false
        var totpBack = false
        var addFirstSettings = false

        composeRule.setContent {
            MyApplicationTheme {
                when (step) {
                    0 -> CodeDetailScreen(
                        account = sampleAccounts.first(),
                        currentTimeSeconds = 100L,
                        isCopied = false,
                        onBack = { detailBack = true },
                        onCopy = {},
                        onEdit = {},
                        onDelete = {}
                    )
                    1 -> SearchScreen(
                        accounts = sampleAccounts,
                        searchQuery = "",
                        currentTimeSeconds = 100L,
                        copiedCodeId = null,
                        onQueryChange = {},
                        onClearQuery = {},
                        onAccountClick = {},
                        onCopyCode = {},
                        onCancel = { searchCancel = true }
                    )
                    2 -> ManualEntryScreen(
                        onCancel = { manualCancel = true },
                        onSave = { _, _, _, _, _, _, _, _, _ -> null }
                    )
                    3 -> LicensesScreen(onBack = { licensesBack = true })
                    4 -> TotpExplanationScreen(
                        currentTimeSeconds = 100L,
                        onContinue = {},
                        onSkip = {},
                        onBack = { totpBack = true }
                    )
                    5 -> AddFirstCodeScreen(
                        currentTimeSeconds = 100L,
                        onAddFirst = {},
                        onDoLater = {},
                        onSettingsClick = { addFirstSettings = true }
                    )
                    6 -> SettingsScreen(
                        biometricEnabled = false,
                        autoLockOption = "immediate",
                        hideCodesWhenLocked = false,
                        onToggleBiometric = {},
                        onAutoLockChange = {},
                        onToggleHideCodes = {},
                        onNavigateToBackupSync = {},
                        onOpenWelcome = {},
                        onOpenTotpMath = {},
                        onOpenLicenses = {}
                    )
                    else -> EmptyStateScreen(onAddFirst = {}, onImport = {})
                }
            }
        }

        composeRule.onNodeWithTag("detail_back_button").performClick()
        assertTrue(detailBack)

        step = 1
        composeRule.onNodeWithTag("search_cancel_button").performClick()
        assertTrue(searchCancel)

        step = 2
        composeRule.onNodeWithTag("manual_entry_cancel_button").performClick()
        assertTrue(manualCancel)

        step = 3
        composeRule.onNodeWithTag("licenses_back_button").performClick()
        assertTrue(licensesBack)

        step = 4
        composeRule.onNodeWithTag("totp_math_back_button").performClick()
        assertTrue(totpBack)

        step = 5
        composeRule.onNodeWithTag("add_first_code_settings").performClick()
        assertTrue(addFirstSettings)

        step = 6
        composeRule.onNodeWithTag("settings_backup_row").performScrollTo().assertIsDisplayed()

        step = 7
        composeRule.onNodeWithTag("empty_add_first_button").assertIsDisplayed()
    }
}
