package com.example

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.model.OnyxAccount
import com.example.ui.components.AccountCodeCard
import com.example.ui.screens.MainScreen
import com.example.ui.theme.MyApplicationTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PinFoldersBaselineAndFeasibilityTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val baselineAccounts = listOf(
        OnyxAccount(id = "b1", issuer = "GitHub", accountName = "user@github.com", secret = "JBSWY3DPEHPK3PXP"),
        OnyxAccount(id = "b2", issuer = "Google", accountName = "user@gmail.com", secret = "GEZDGNBVGY3TQOJQ"),
        OnyxAccount(id = "b3", issuer = "Cloudflare", accountName = "admin@cf.io", secret = "MFRGGZDFMZTWQ2LK"),
        OnyxAccount(id = "b4", issuer = "Figma", accountName = "design@figma.com", secret = "KRSXG5CTMVRXEZLU")
    )

    private fun beforeDir(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        val root = if (File(cwd, "docs").exists()) cwd else cwd.parentFile ?: cwd
        return File(root, "docs/pin-folders/evidence/before").apply { mkdirs() }
    }

    private fun savePng(bitmap: Bitmap, outFile: File) {
        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
    }

    private fun renderContentToBitmap(
        widthDp: Int = 390,
        heightDp: Int = 844,
        content: @Composable () -> Unit
    ): Bitmap {
        val density = composeRule.activity.resources.displayMetrics.density
        val wPx = (widthDp * density).roundToInt()
        val hPx = (heightDp * density).roundToInt()

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(modifier = Modifier.size(width = widthDp.dp, height = heightDp.dp)) {
                        content()
                    }
                }
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()

        var bmp: Bitmap? = null
        composeRule.runOnUiThread {
            val contentRoot = composeRule.activity.findViewById<ViewGroup>(android.R.id.content)
            contentRoot.measure(
                View.MeasureSpec.makeMeasureSpec(wPx, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(hPx, View.MeasureSpec.EXACTLY)
            )
            contentRoot.layout(0, 0, wPx, hPx)
            val out = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            contentRoot.draw(canvas)
            bmp = out
        }
        return bmp!!
    }

    @Test
    @Config(sdk = [29], qualifiers = "ar-xhdpi")
    fun `api29 baseline capture populated and empty and verify springs`() {
        val dir = beforeDir()

        val populatedBmp = renderContentToBitmap {
            MainScreen(
                accounts = baselineAccounts,
                currentTimeSeconds = 1_700_000_012L,
                copiedCodeId = null,
                onAccountClick = {},
                onCopyCode = {},
                onSearchClick = {},
                onAddClick = {}
            )
        }
        assertTrue(populatedBmp.width > 0 && populatedBmp.height > 0)
        savePng(populatedBmp, File(dir, "before_main_populated_api29.png"))

        // Verify overshoot CubicBezierEasing works accurately without crashing
        val springMenu = CubicBezierEasing(0.2f, 1.25f, 0.35f, 1.0f)
        val springDone = CubicBezierEasing(0.2f, 1.3f, 0.35f, 1.0f)
        val peakMenu = (0..100).maxOf { springMenu.transform(it / 100f) }
        val peakDone = (0..100).maxOf { springDone.transform(it / 100f) }
        assertTrue("Menu overshoot expected > 1.0, got $peakMenu", peakMenu > 1.0f)
        assertTrue("Done icon overshoot expected > 1.0, got $peakDone", peakDone > 1.0f)
        assertEquals(1.0f, springMenu.transform(1f), 0.001f)
    }

    @Test
    @Config(sdk = [29], qualifiers = "ar-xhdpi")
    fun `api29 baseline capture empty state`() {
        val dir = beforeDir()
        val emptyBmp = renderContentToBitmap {
            MainScreen(
                accounts = emptyList(),
                currentTimeSeconds = 1_700_000_012L,
                copiedCodeId = null,
                onAccountClick = {},
                onCopyCode = {},
                onSearchClick = {},
                onAddClick = {}
            )
        }
        savePng(emptyBmp, File(dir, "before_main_empty_api29.png"))
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-xhdpi")
    fun `measure baseline single tap vs double tap behavior`() {
        var tapped = 0
        var opened = 0
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                AccountCodeCard(
                    account = baselineAccounts.first(),
                    formattedCode = "123 · 456",
                    remainingSeconds = 18,
                    isCopied = false,
                    onCopy = { tapped++ },
                    onOpenDetails = { opened++ }
                )
            }
        }
        composeRule.onNodeWithTag("account_item_b1").performTouchInput { click() }
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        assertEquals(1, tapped)
        assertEquals(0, opened)

        composeRule.onNodeWithTag("account_item_b1").performTouchInput { doubleClick() }
        composeRule.mainClock.advanceTimeBy(100L)
        composeRule.waitForIdle()
        assertEquals(1, opened)
    }

    @Test
    @Config(sdk = [29], qualifiers = "ar-xhdpi")
    fun `api29 haze composable renders safely without crash`() {
        composeRule.setContent {
            MyApplicationTheme {
                val hazeState = HazeState()
                Box(modifier = Modifier.size(200.dp)) {
                    Box(modifier = Modifier.fillMaxSize().hazeSource(hazeState))
                    Box(modifier = Modifier.fillMaxSize().hazeEffect(state = hazeState))
                }
            }
        }
        composeRule.waitForIdle()
    }
}
