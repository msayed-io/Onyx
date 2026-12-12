package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.model.OnyxAccount
import com.example.ui.components.AccountCodeCard
import com.example.ui.components.computeDisplayedProgress
import com.example.ui.components.computeTimerGlowStops
import com.example.ui.screens.CodeDetailScreen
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
@Config(sdk = [34])
class TimerGlowMathAndUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `refill easeOutCubic matches 900ms curve and reduced motion uses discrete steps`() {
        assertEquals(0f, computeDisplayedProgress(1f, 0L, 30, 30, reducedMotion = false), 1e-4f)
        // k = 450/900 = 0.5 -> 1 - (1 - 0.5)^3 = 0.875
        assertEquals(0.875f, computeDisplayedProgress(1f, 450L, 30, 30, reducedMotion = false), 1e-4f)
        assertEquals(0.95f, computeDisplayedProgress(0.95f, 900L, 28, 30, reducedMotion = false), 1e-4f)

        // Reduced motion ignores sub-second refill and uses remainingSeconds / period
        assertEquals(15f / 30f, computeDisplayedProgress(0.99f, 0L, 15, 30, reducedMotion = true), 1e-4f)
    }

    @Test
    fun `css gradient stop fixup remains monotonically non-decreasing across bounds`() {
        val full = computeTimerGlowStops(1f)
        assertEquals(1.17f, full.bigP, 1e-4f)
        assertEquals(1.22f, full.textSpan, 1e-4f)
        assertTrue(full.hasGlow)
        assertFalse(full.isSolidLow)
        for (i in 1 until full.textPositions.size) {
            assertTrue(full.textPositions[i] >= full.textPositions[i - 1])
        }
        for (i in 1 until full.glowPositions.size) {
            assertTrue(full.glowPositions[i] >= full.glowPositions[i - 1])
        }

        val mid = computeTimerGlowStops(0.5f)
        assertEquals(0.545f, mid.bigP, 1e-4f)
        assertEquals(1f, mid.textSpan, 1e-4f)
        assertTrue(mid.hasGlow)
        assertFalse(mid.isSolidLow)

        val nearEnd = computeTimerGlowStops(0.01f)
        assertTrue(nearEnd.isSolidLow)
        assertTrue(nearEnd.hasGlow)

        val end = computeTimerGlowStops(0f)
        assertTrue(end.isSolidLow)
        assertFalse(end.hasGlow)
    }

    @Test
    fun `account code card displays issuer and semantic otp code without countdown ring`() {
        val account = OnyxAccount(
            id = "acc_1",
            issuer = "GitHub",
            accountName = "dev@github.com",
            secret = "JBSWY3DPEHPK3PXP",
            algorithm = "SHA-1",
            digits = 6,
            period = 30
        )
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                AccountCodeCard(
                    account = account,
                    formattedCode = "482 · 913",
                    remainingSeconds = 18,
                    isCopied = false,
                    onCopy = {},
                    onOpenDetails = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithText("GitHub").assertIsDisplayed()
        composeRule.onNodeWithText("482 · 913").assertIsDisplayed()
        composeRule.onNodeWithText("18").assertDoesNotExist()
    }

    @Test
    fun `code detail screen displays otp timer and preserved seconds caption`() {
        val account = OnyxAccount(
            id = "acc_2",
            issuer = "Vercel",
            accountName = "team@vercel.app",
            secret = "JBSWY3DPEHPK3PXP",
            algorithm = "SHA-1",
            digits = 6,
            period = 30
        )
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                CodeDetailScreen(
                    account = account,
                    currentTimeSeconds = 59L,
                    isCopied = false,
                    onBack = {},
                    onCopy = {},
                    onEdit = {},
                    onDelete = {}
                )
            }
        }
        val expectedCode = com.example.crypto.TotpGenerator.formatCodeWithDot(
            com.example.crypto.TotpGenerator.generateTotp(account.secret, 59L, 30, 6, "SHA-1")
        )
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithText("Vercel").assertIsDisplayed()
        composeRule.onNodeWithText("1 second").assertIsDisplayed()
        composeRule.onNodeWithText(expectedCode).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "ar")
    fun `code detail screen displays Arabic localization under Arabic locale`() {
        val account = OnyxAccount(
            id = "acc_ar",
            issuer = "Vercel",
            accountName = "team@vercel.app",
            secret = "JBSWY3DPEHPK3PXP",
            algorithm = "SHA-1",
            digits = 6,
            period = 30
        )
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                CodeDetailScreen(
                    account = account,
                    currentTimeSeconds = 59L,
                    isCopied = false,
                    onBack = {},
                    onCopy = {},
                    onEdit = {},
                    onDelete = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithText("Vercel").assertIsDisplayed()
        composeRule.onNodeWithText("١ ثانية").assertIsDisplayed()
        composeRule.onNodeWithText("الرمز").assertIsDisplayed()
    }
}
