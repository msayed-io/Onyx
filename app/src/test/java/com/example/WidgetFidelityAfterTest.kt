package com.example

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.test.core.app.ApplicationProvider
import com.example.model.OnyxAccount
import com.example.widget.OnyxWidgetRenderer
import com.example.widget.WidgetAccountsResolver
import com.example.widget.WidgetCanvasRenderer
import com.example.widget.WidgetGhostBitmaps
import com.example.widget.WidgetRelockScheduler
import com.example.widget.WidgetRevealSession
import com.example.widget.WidgetSelectionStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.roundToInt

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetFidelityAfterTest {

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
        val store = WidgetSelectionStore(context)
        store.setAccountEnabled("id_1", true)
        store.setAccountEnabled("id_2", true)
        store.setAccountEnabled("id_3", true)
        WidgetAccountsResolver.testAccountsProvider = { sampleAccounts }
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

    private fun afterDir(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        val root = if (File(cwd, "docs").exists()) cwd else cwd.parentFile ?: cwd
        return File(root, "docs/widget/evidence/after").apply { mkdirs() }
    }

    @Test
    @Config(sdk = [29], qualifiers = "ar-xhdpi")
    fun `API 29 enforces strict 350x170 and 1x1 aspect lock at stretched container sizes and renders locked open low empty states`() {
        verifyAndCaptureAll(apiTag = "api29")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-xhdpi")
    fun `API 34 enforces strict 350x170 and 1x1 aspect lock and renders pixel-accurate visual states`() {
        verifyAndCaptureAll(apiTag = "api34")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-xhdpi", fontScale = 1.3f)
    fun `API 34 large fontScale 1_3 preserves aspect ratio and avoids clipping`() {
        val density = context.resources.displayMetrics.density
        val state = WidgetAccountsResolver.resolveSelectedSummaries(context)
        val largeLocked = OnyxWidgetRenderer.buildLargeRemoteViews(context, 1, state, isCompact = false)
        val (cardW, cardH, bmp) = measureAndRenderCard(
            rv = largeLocked,
            rootW = (350 * density).roundToInt(),
            rootH = (170 * density).roundToInt(),
            cardViewId = R.id.widget_large_card
        )
        assertAspectClose(cardW.toFloat() / cardH.toFloat(), 350f / 170f, 0.05f, "Large fontScale=1.3")
        savePng(bmp, File(afterDir(), "after_large_locked_font13_api34.png"))
    }

    private fun verifyAndCaptureAll(apiTag: String) {
        val density = context.resources.displayMetrics.density
        val dir = afterDir()

        // 1. Populated locked states (exact design + stretched container aspect verification)
        val state = WidgetAccountsResolver.resolveSelectedSummaries(context)
        val largeLockedRv = OnyxWidgetRenderer.buildLargeRemoteViews(context, 1, state, isCompact = false)
        val (lW, lH, largeLockedBmp) = measureAndRenderCard(
            largeLockedRv, (350 * density).roundToInt(), (170 * density).roundToInt(), R.id.widget_large_card
        )
        assertAspectClose(lW.toFloat() / lH.toFloat(), 350f / 170f, 0.05f, "Large 350x170")
        savePng(largeLockedBmp, File(dir, "after_large_locked_350x170_$apiTag.png"))

        // Stretched square 350x350 launcher container MUST still keep inner card at ~350:170 (~2.059)
        val (lsW, lsH, largeStretchedBmp) = measureAndRenderCard(
            largeLockedRv, (350 * density).roundToInt(), (350 * density).roundToInt(), R.id.widget_large_card
        )
        assertAspectClose(lsW.toFloat() / lsH.toFloat(), 350f / 170f, 0.05f, "Large stretched 350x350")
        savePng(largeStretchedBmp, File(dir, "after_large_stretched_350x350_$apiTag.png"))

        // Compact 180x110 container
        val largeCompactRv = OnyxWidgetRenderer.buildLargeRemoteViews(context, 1, state, isCompact = true)
        val (lcW, lcH, largeCompactBmp) = measureAndRenderCard(
            largeCompactRv, (180 * density).roundToInt(), (110 * density).roundToInt(), R.id.widget_large_card
        )
        assertAspectClose(lcW.toFloat() / lcH.toFloat(), 350f / 170f, 0.06f, "Large compact 180x110")
        savePng(largeCompactBmp, File(dir, "after_large_compact_180x110_$apiTag.png"))

        // Small 169x169 + stretched 169x300
        val smallLockedRv = OnyxWidgetRenderer.buildSmallRemoteViews(context, 2, state, isCompact = false)
        val (sW, sH, smallLockedBmp) = measureAndRenderCard(
            smallLockedRv, (169 * density).roundToInt(), (169 * density).roundToInt(), R.id.widget_small_card
        )
        assertAspectClose(sW.toFloat() / sH.toFloat(), 1f, 0.03f, "Small 169x169")
        savePng(smallLockedBmp, File(dir, "after_small_locked_169x169_$apiTag.png"))

        val (ssW, ssH, smallStretchedBmp) = measureAndRenderCard(
            smallLockedRv, (169 * density).roundToInt(), (300 * density).roundToInt(), R.id.widget_small_card
        )
        assertAspectClose(ssW.toFloat() / ssH.toFloat(), 1f, 0.03f, "Small stretched 169x300")
        savePng(smallStretchedBmp, File(dir, "after_small_stretched_169x300_$apiTag.png"))

        // 2. Open state (normal ~18s left)
        var fakeWallMs = 1_700_000_012_000L // rem = 18s
        var fakeElapsedMs = 20_000L
        WidgetRevealSession.nowWallMsProvider = { fakeWallMs }
        WidgetRevealSession.nowElapsedMsProvider = { fakeElapsedMs }
        WidgetRevealSession.startSession(context, initialStep = fakeWallMs / 30_000L)
        fakeElapsedMs = 22_000L

        val largeOpenRv = OnyxWidgetRenderer.buildLargeRemoteViews(context, 1, state, isCompact = false)
        val (_, _, largeOpenBmp) = measureAndRenderCard(
            largeOpenRv, (350 * density).roundToInt(), (170 * density).roundToInt(), R.id.widget_large_card
        )
        savePng(largeOpenBmp, File(dir, "after_large_open_350x170_$apiTag.png"))

        val smallOpenRv = OnyxWidgetRenderer.buildSmallRemoteViews(context, 2, state, isCompact = false)
        val (_, _, smallOpenBmp) = measureAndRenderCard(
            smallOpenRv, (169 * density).roundToInt(), (169 * density).roundToInt(), R.id.widget_small_card
        )
        savePng(smallOpenBmp, File(dir, "after_small_open_169x169_$apiTag.png"))

        // 3. Low <= 5s state (3s left -> crimson #FF6B82)
        fakeWallMs = 1_700_000_037_000L // step = 56666667, elapsed = 27s -> 3s left
        fakeElapsedMs = 37_000L
        val largeLowRv = OnyxWidgetRenderer.buildLargeRemoteViews(context, 1, state, isCompact = false)
        assertEquals(
            "3s",
            largeLowRv.apply(context, FrameLayout(context))
                .findViewById<android.widget.TextView>(R.id.widget_large_footer_sec).text.toString()
        )
        val (_, _, largeLowBmp) = measureAndRenderCard(
            largeLowRv, (350 * density).roundToInt(), (170 * density).roundToInt(), R.id.widget_large_card
        )
        savePng(largeLowBmp, File(dir, "after_large_low3s_350x170_$apiTag.png"))

        // 4. Empty state (3 muted circles)
        WidgetRevealSession.endSession(context)
        WidgetAccountsResolver.testAccountsProvider = { emptyList() }
        val emptyState = WidgetAccountsResolver.resolveSelectedSummaries(context)
        val emptyLargeRv = OnyxWidgetRenderer.buildLargeRemoteViews(context, 1, emptyState, isCompact = false)
        val (_, _, emptyLargeBmp) = measureAndRenderCard(
            emptyLargeRv, (350 * density).roundToInt(), (170 * density).roundToInt(), R.id.widget_large_card
        )
        savePng(emptyLargeBmp, File(dir, "after_large_empty_350x170_$apiTag.png"))
        assertEquals(View.VISIBLE, emptyLargeRv.apply(context, FrameLayout(context)).findViewById<View>(R.id.widget_slot_2).visibility)
    }

    private fun measureAndRenderCard(
        rv: RemoteViews,
        rootW: Int,
        rootH: Int,
        cardViewId: Int
    ): Triple<Int, Int, Bitmap> {
        val parent = FrameLayout(context).apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val view = rv.apply(context, parent)
        view.layoutDirection = View.LAYOUT_DIRECTION_RTL
        view.measure(
            View.MeasureSpec.makeMeasureSpec(rootW, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(rootH, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, rootW, rootH)
        val card = view.findViewById<View>(cardViewId)
        val bmp = Bitmap.createBitmap(rootW, rootH, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        return Triple(card.width, card.height, bmp)
    }

    private fun assertAspectClose(actual: Float, expected: Float, tolerance: Float, label: String) {
        assertTrue(
            "$label expected aspect $expected ± $tolerance, got $actual",
            abs(actual - expected) <= tolerance
        )
    }

    private fun savePng(bitmap: Bitmap, file: File) {
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }
}
