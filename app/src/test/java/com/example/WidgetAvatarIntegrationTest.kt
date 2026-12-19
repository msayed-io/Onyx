package com.example

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.os.Looper
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.example.data.AccountIconBitmapCache
import com.example.model.OnyxAccount
import com.example.viewmodel.OnyxViewModel
import com.example.widget.OnyxWidgetRenderer
import com.example.widget.WidgetAccountSummaryMapper
import com.example.widget.WidgetAccountsResolver
import com.example.widget.WidgetCanvasRenderer
import com.example.widget.WidgetGhostBitmaps
import com.example.widget.WidgetRelockScheduler
import com.example.widget.WidgetRevealSession
import com.example.widget.WidgetSelectionStore
import com.example.widget.WidgetUpdateDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-xhdpi")
class WidgetAvatarIntegrationTest {

    private lateinit var context: Application

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(WidgetSelectionStore.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        WidgetRevealSession.resetForTesting(context)
        WidgetRelockScheduler.disableBackgroundSchedulingForTesting = true
        WidgetAccountsResolver.clearInProcessAccountsForTesting()
        WidgetUpdateDispatcher.onDispatchForTesting = null
        WidgetGhostBitmaps.clearCacheForTesting()
        WidgetCanvasRenderer.clearCacheForTesting()
        AccountIconBitmapCache.evictAll()
    }

    @After
    fun tearDown() {
        WidgetRevealSession.resetForTesting(context)
        WidgetRelockScheduler.resetForTesting(context)
        WidgetRelockScheduler.disableBackgroundSchedulingForTesting = false
        WidgetAccountsResolver.clearInProcessAccountsForTesting()
        WidgetUpdateDispatcher.onDispatchForTesting = null
        WidgetGhostBitmaps.clearCacheForTesting()
        WidgetCanvasRenderer.clearCacheForTesting()
        AccountIconBitmapCache.evictAll()
    }

    @Test
    fun `recognized brand renders vector icon in widget header and slots instead of initial letter`() {
        val github = OnyxAccount(
            id = "gh_1",
            issuer = "GitHub",
            accountName = "octocat@github.com",
            secret = "JBSWY3DPEHPK3PXP"
        )
        val googleCustomName = OnyxAccount(
            id = "gg_2",
            displayName = "حساب العمل",
            issuer = "Google",
            accountName = "work@gmail.com",
            secret = "GEZDGNBVGY3TQOJQ"
        )
        val unknown = OnyxAccount(
            id = "unk_3",
            issuer = "My Private Vault",
            accountName = "admin@private.local",
            secret = "MFRGGZDFMZTWQ2LK"
        )

        val ghSummary = WidgetAccountSummaryMapper.fromAccount(github)
        val ggSummary = WidgetAccountSummaryMapper.fromAccount(googleCustomName)
        val unkSummary = WidgetAccountSummaryMapper.fromAccount(unknown)

        assertEquals("github", ghSummary.brandId)
        assertEquals("google", ggSummary.brandId)
        assertEquals("حساب العمل", ggSummary.issuer)
        assertNull(unkSummary.brandId)

        // Header avatar for GitHub differs from plain initial letter bitmap and fits compact memory budget
        val ghHeader = WidgetCanvasRenderer.getHeaderAvatarBitmap(context, ghSummary)
        val ghLetter = WidgetCanvasRenderer.getHeaderLetterBitmap(context, ghSummary.badgeLetter)
        assertEquals(52, ghHeader.width)
        assertEquals(52, ghHeader.height)
        assertFalse(bitmapsEqual(ghHeader, ghLetter))

        // Slot avatar for active Google & inactive GitHub both differ from plain initial dot bitmaps
        val ggSlotActive = WidgetCanvasRenderer.getSlotAvatarBitmap(context, ggSummary, isActive = true, isEmpty = false)
        val ggDotActive = WidgetCanvasRenderer.getSlotDotBitmap(context, ggSummary.circleInitial, ggSummary.accentColorArgb, isActive = true, isEmpty = false)
        assertEquals(84, ggSlotActive.width)
        assertEquals(84, ggSlotActive.height)
        assertFalse(bitmapsEqual(ggSlotActive, ggDotActive))

        val ghSlotInactive = WidgetCanvasRenderer.getSlotAvatarBitmap(context, ghSummary, isActive = false, isEmpty = false)
        val ghDotInactive = WidgetCanvasRenderer.getSlotDotBitmap(context, ghSummary.circleInitial, ghSummary.accentColorArgb, isActive = false, isEmpty = false)
        assertFalse(bitmapsEqual(ghSlotInactive, ghDotInactive))

        // Unknown service falls back identically to initial letter & dot
        val unkHeader = WidgetCanvasRenderer.getHeaderAvatarBitmap(context, unkSummary)
        val unkLetter = WidgetCanvasRenderer.getHeaderLetterBitmap(context, unkSummary.badgeLetter)
        assertTrue(bitmapsEqual(unkHeader, unkLetter))

        val unkSlot = WidgetCanvasRenderer.getSlotAvatarBitmap(context, unkSummary, isActive = true, isEmpty = false)
        val unkDot = WidgetCanvasRenderer.getSlotDotBitmap(context, unkSummary.circleInitial, unkSummary.accentColorArgb, isActive = true, isEmpty = false)
        assertTrue(bitmapsEqual(unkSlot, unkDot))

        // Large & Small RemoteViews inflate cleanly with custom displayName title
        val store = WidgetSelectionStore(context)
        store.setAccountEnabled("gg_2", true)
        store.setAccountEnabled("gh_1", true)
        store.setAccountEnabled("unk_3", true)
        WidgetAccountsResolver.testAccountsProvider = { listOf(googleCustomName, github, unknown) }

        val resolved = WidgetAccountsResolver.resolveSelectedSummaries(context)
        val largeView = OnyxWidgetRenderer.renderLargeWidget(context, 10, null, resolved)
            .apply(context, FrameLayout(context))
        val smallView = OnyxWidgetRenderer.renderSmallWidget(context, 11, null, resolved)
            .apply(context, FrameLayout(context))

        assertEquals("حساب العمل", largeView.findViewById<TextView>(R.id.widget_large_issuer).text.toString())
        assertEquals("حساب العمل", smallView.findViewById<TextView>(R.id.widget_small_issuer).text.toString())
        assertEquals(View.GONE, largeView.findViewById<View>(R.id.widget_large_letter_img).visibility)
        assertNotNull(largeView.findViewById<ImageView>(R.id.widget_slot_0_img).drawable)
        assertNotNull(largeView.findViewById<ImageView>(R.id.widget_slot_1_img).drawable)
        assertNotNull(largeView.findViewById<ImageView>(R.id.widget_slot_2_img).drawable)
        assertNotNull(smallView.findViewById<ImageView>(R.id.widget_small_letter_img).drawable)
    }

    @Test
    fun `custom photo renders in widget header and slot and suppressed brand falls back to letter`() {
        val photoFile = File(context.filesDir, "test_widget_photo.png")
        createSolidPng(photoFile, Color.rgb(18, 175, 220))

        val withPhoto = OnyxAccount(
            id = "photo_1",
            issuer = "GitHub",
            accountName = "dev@github.com",
            secret = "JBSWY3DPEHPK3PXP",
            customIconPath = photoFile.absolutePath,
            customIconVersion = 1,
            brandIconSuppressed = false
        )
        val photoSummary = WidgetAccountSummaryMapper.fromAccount(withPhoto)
        val headerPhoto = WidgetCanvasRenderer.getHeaderAvatarBitmap(context, photoSummary)
        val slotPhoto = WidgetCanvasRenderer.getSlotAvatarBitmap(context, photoSummary, isActive = true, isEmpty = false)

        // Center pixel must match our cyan photo color
        val centerHeaderPixel = headerPhoto.getPixel(26, 26)
        val centerSlotPixel = slotPhoto.getPixel(42, 42)
        assertTrue(Color.blue(centerHeaderPixel) > 190 && Color.red(centerHeaderPixel) < 60)
        assertTrue(Color.blue(centerSlotPixel) > 190 && Color.red(centerSlotPixel) < 60)

        // Overwrite photo with emerald green and bump version -> cache serves updated photo immediately
        createSolidPng(photoFile, Color.rgb(24, 195, 92))
        val updatedPhotoSummary = WidgetAccountSummaryMapper.fromAccount(
            withPhoto.copy(customIconVersion = 2)
        )
        val updatedHeader = WidgetCanvasRenderer.getHeaderAvatarBitmap(context, updatedPhotoSummary)
        val updatedCenterPixel = updatedHeader.getPixel(26, 26)
        assertTrue(Color.green(updatedCenterPixel) > 170 && Color.blue(updatedCenterPixel) < 130)

        // Suppressing brand icon (without custom photo) falls back cleanly to initial letter
        val suppressedSummary = WidgetAccountSummaryMapper.fromAccount(
            withPhoto.copy(customIconPath = null, customIconVersion = 3, brandIconSuppressed = true)
        )
        assertNull(suppressedSummary.brandId)
        val suppressedHeader = WidgetCanvasRenderer.getHeaderAvatarBitmap(context, suppressedSummary)
        val expectedLetter = WidgetCanvasRenderer.getHeaderLetterBitmap(context, suppressedSummary.badgeLetter)
        assertTrue(bitmapsEqual(suppressedHeader, expectedLetter))

        photoFile.delete()
    }

    @Test
    fun `OnyxViewModel icon mutations dispatch widget sync and resolve updated avatars immediately`() {
        var dispatchCount = 0
        WidgetUpdateDispatcher.onDispatchForTesting = { dispatchCount++ }

        val vm = OnyxViewModel(context)
        assertNull(vm.addAccount(issuer = "GitHub", accountName = "user@github.com", secret = "JBSWY3DPEHPK3PXP"))
        val accountId = vm.accounts.value.single().id
        assertTrue(vm.setAccountInWidget(accountId, true))

        // Initially resolves brandId = github
        val initialSummary = WidgetAccountsResolver.resolveSelectedSummaries(context).activeAccount!!
        assertEquals("github", initialSummary.brandId)

        // Remove icon -> dispatches sync & resolves brandIconSuppressed = true immediately
        val beforeRemove = dispatchCount
        vm.removeAccountIcon(accountId)
        assertTrue(dispatchCount > beforeRemove)
        val afterRemove = WidgetAccountsResolver.resolveSelectedSummaries(context).activeAccount!!
        assertTrue(afterRemove.brandIconSuppressed)
        assertNull(afterRemove.brandId)

        // Restore brand icon -> dispatches sync & restores github brandId immediately
        val beforeRestore = dispatchCount
        vm.useBrandIconForAccount(accountId)
        assertTrue(dispatchCount > beforeRestore)
        val afterRestore = WidgetAccountsResolver.resolveSelectedSummaries(context).activeAccount!!
        assertFalse(afterRestore.brandIconSuppressed)
        assertEquals("github", afterRestore.brandId)

        // Set custom photo -> dispatches sync & resolves customIconPath immediately
        val srcFile = File(context.filesDir, "vm_photo_pick.png")
        createSolidPng(srcFile, Color.rgb(218, 90, 22))
        val beforePhoto = dispatchCount
        vm.setAccountCustomIcon(accountId, Uri.fromFile(srcFile))
        // Wait briefly for IO bitmap decode coroutine & Main looper continuation in test
        val deadline = System.currentTimeMillis() + 3_000L
        while (vm.accounts.value.single().customIconPath == null && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(dispatchCount > beforePhoto)
        val afterPhoto = WidgetAccountsResolver.resolveSelectedSummaries(context).activeAccount!!
        assertNotNull(afterPhoto.customIconPath)
        assertNotEquals(0, afterPhoto.customIconVersion)

        srcFile.delete()
    }

    private fun createSolidPng(file: File, color: Int) {
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawColor(color)
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()
    }

    private fun bitmapsEqual(a: Bitmap, b: Bitmap): Boolean {
        if (a.width != b.width || a.height != b.height) return false
        val pa = IntArray(a.width * a.height)
        val pb = IntArray(b.width * b.height)
        a.getPixels(pa, 0, a.width, 0, 0, a.width, a.height)
        b.getPixels(pb, 0, b.width, 0, 0, b.width, b.height)
        return pa.contentEquals(pb)
    }
}
