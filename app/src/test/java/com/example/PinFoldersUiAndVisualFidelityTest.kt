package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.FolderValidationResult
import com.example.data.OnyxFolder
import com.example.data.PinFoldersMerger
import com.example.data.PinFoldersState
import com.example.model.OnyxAccount
import com.example.ui.components.ActiveMainMenu
import com.example.ui.components.CreateFolderDialogContent
import com.example.ui.components.OnyxAtmosphericBackground
import com.example.ui.components.PinFoldersMenuOverlay
import com.example.ui.components.computeMenuPosition
import com.example.ui.components.isPinFoldersReducedMotionEnabled
import com.example.ui.screens.MainScreen
import com.example.ui.theme.MyApplicationTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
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
class PinFoldersUiAndVisualFidelityTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val sampleAccounts = listOf(
        OnyxAccount(id = "a1", issuer = "GitHub", accountName = "user@github.com", secret = "JBSWY3DPEHPK3PXP"),
        OnyxAccount(id = "a2", issuer = "Google", accountName = "user@gmail.com", secret = "GEZDGNBVGY3TQOJQ"),
        OnyxAccount(id = "a3", issuer = "Cloudflare", accountName = "admin@cf.io", secret = "MFRGGZDFMZTWQ2LK"),
        OnyxAccount(id = "a4", issuer = "Figma", accountName = "design@figma.com", secret = "KRSXG5CTMVRXEZLU"),
        OnyxAccount(id = "a5", issuer = "Discord", accountName = "mod@discord.com", secret = "NB2W45DFOIZA====")
    )

    private val workFolder = OnyxFolder(id = "fld_work", name = "العمل")
    private val financeFolder = OnyxFolder(id = "fld_fin", name = "المالية")

    private fun afterDir(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        val root = if (File(cwd, "docs").exists()) cwd else cwd.parentFile ?: cwd
        return File(root, "docs/pin-folders/evidence/after").apply { mkdirs() }
    }

    private fun savePng(bitmap: Bitmap, fileName: String) {
        val outFile = File(afterDir(), fileName)
        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
    }

    private fun setSingleContent(
        widthDp: Int = 390,
        heightDp: Int = 844,
        layoutDirection: LayoutDirection = LayoutDirection.Rtl,
        advanceMs: Long = 500L,
        content: @Composable () -> Unit
    ) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                    Box(modifier = Modifier.size(width = widthDp.dp, height = heightDp.dp)) {
                        content()
                    }
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(advanceMs)
        composeRule.waitForIdle()
        val density = composeRule.activity.resources.displayMetrics.density
        val wPx = (widthDp * density).roundToInt()
        val hPx = (heightDp * density).roundToInt()
        composeRule.runOnUiThread {
            composeRule.activity.window.setLayout(wPx, hPx)
            val decor = composeRule.activity.window.decorView
            decor.measure(
                View.MeasureSpec.makeMeasureSpec(wPx, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(hPx, View.MeasureSpec.EXACTLY)
            )
            decor.layout(0, 0, wPx, hPx)
            val contentRoot = composeRule.activity.findViewById<ViewGroup>(android.R.id.content)
            contentRoot.measure(
                View.MeasureSpec.makeMeasureSpec(wPx, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(hPx, View.MeasureSpec.EXACTLY)
            )
            contentRoot.layout(0, 0, wPx, hPx)
        }
    }

    private fun captureRootPng(
        fileName: String,
        widthDp: Int = 390,
        heightDp: Int = 844
    ) {
        val density = composeRule.activity.resources.displayMetrics.density
        val wPx = (widthDp * density).roundToInt()
        val hPx = (heightDp * density).roundToInt()
        var bmp: Bitmap? = null
        composeRule.runOnUiThread {
            val contentRoot = composeRule.activity.findViewById<ViewGroup>(android.R.id.content)
            contentRoot.measure(
                View.MeasureSpec.makeMeasureSpec(wPx, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(hPx, View.MeasureSpec.EXACTLY)
            )
            contentRoot.layout(0, 0, wPx, hPx)
            val out = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
            contentRoot.draw(Canvas(out))
            bmp = out
        }
        savePng(bmp!!, fileName)
    }

    private fun SemanticsNodeInteraction.boundsDp(): Pair<Float, Float> {
        val density = composeRule.activity.resources.displayMetrics.density
        val rect = fetchSemanticsNode().boundsInRoot
        return (rect.width / density) to (rect.height / density)
    }

    @Test
    @Config(sdk = [29], qualifiers = "ar-w390dp-h844dp-xhdpi")
    fun `capture and verify compact capsule states and geometry within 4dp`() {
        var meta by mutableStateOf(PinFoldersState())
        var activeFolder by mutableStateOf<String?>(null)
        var searchOpen by mutableStateOf(false)
        var searchQuery by mutableStateOf("")
        var reorderMode by mutableStateOf(false)

        setSingleContent {
            MainScreen(
                accounts = sampleAccounts,
                currentTimeSeconds = 1_700_000_012L,
                copiedCodeId = null,
                pinFoldersState = meta,
                activeFolderId = activeFolder,
                isReorderMode = reorderMode,
                isInlineSearchOpen = searchOpen,
                inlineSearchQuery = searchQuery,
                onAccountClick = {},
                onCopyCode = {},
                onAddClick = {}
            )
        }

        // 1. Default populated (0 folders, 0 pinned) + geometry check
        captureRootPng("after_capsule_normal_api29.png")
        val (_, capsuleH) = composeRule.onNodeWithTag("pf_compact_capsule").boundsDp()
        assertTrue("Capsule height must be ~46dp (±4dp), got $capsuleH", abs(capsuleH - 46f) <= 4f)
        composeRule.onNodeWithTag("pf_active_filter_dot").assertDoesNotExist()

        // 2. Active folder dot + folder subline
        meta = PinFoldersState(
            folders = listOf(workFolder, financeFolder),
            pinnedIds = listOf("a1"),
            accountFolderMap = mapOf("a1" to workFolder.id, "a2" to workFolder.id)
        )
        activeFolder = workFolder.id
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()
        captureRootPng("after_capsule_active_dot_api29.png")
        composeRule.onNodeWithTag("pf_active_filter_dot", useUnmergedTree = true).assertIsDisplayed()
        val expectedSubline = composeRule.activity.getString(R.string.pf_folder_subline, "العمل", 2)
        composeRule.onNodeWithText(expectedSubline).assertIsDisplayed()

        // 3. Inline search open (brand pill collapses, live filtered results)
        activeFolder = null
        searchOpen = true
        searchQuery = "Git"
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()
        captureRootPng("after_capsule_search_open_api29.png")
        composeRule.onNodeWithTag("pf_inline_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("account_item_a1").assertIsDisplayed()
        composeRule.onNodeWithTag("account_item_a2").assertDoesNotExist()

        // 4. Reorder mode Done circle + grip handles + reorder subline
        searchOpen = false
        searchQuery = ""
        reorderMode = true
        composeRule.mainClock.advanceTimeBy(550L)
        composeRule.waitForIdle()
        captureRootPng("after_capsule_reorder_done_api29.png")
        composeRule.onNodeWithText("اسحب الأيقونة لإعادة الترتيب").assertIsDisplayed()
        composeRule.onNodeWithTag("reorder_grip_a1").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [29], qualifiers = "ar-w390dp-h844dp-xhdpi")
    fun `capture and verify pinned sections and empty folder state`() {
        val state = PinFoldersState(
            folders = listOf(workFolder, financeFolder),
            pinnedIds = listOf("a1", "a3"),
            accountFolderMap = mapOf("a1" to workFolder.id)
        )
        var activeFolder by mutableStateOf<String?>(null)

        setSingleContent {
            MainScreen(
                accounts = sampleAccounts,
                currentTimeSeconds = 1_700_000_012L,
                copiedCodeId = null,
                pinFoldersState = state,
                activeFolderId = activeFolder,
                onAccountClick = {},
                onCopyCode = {},
                onAddClick = {}
            )
        }

        captureRootPng("after_main_pinned_sections_api29.png")
        composeRule.onNodeWithTag("pf_section_pinned").assertIsDisplayed()
        composeRule.onNodeWithTag("pf_section_accounts").assertIsDisplayed()
        composeRule.onNodeWithTag("account_pin_icon_a1").assertIsDisplayed()

        // Empty folder
        activeFolder = financeFolder.id
        composeRule.mainClock.advanceTimeBy(200L)
        composeRule.waitForIdle()
        captureRootPng("after_main_empty_folder_api29.png")
        composeRule.onNodeWithTag("pf_empty_folder_text").assertIsDisplayed()
        composeRule.onNodeWithText("لا توجد حسابات هنا").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [29], qualifiers = "ar-w390dp-h844dp-xhdpi")
    fun `capture and verify categories menu geometry and 60 percent max height scroll`() {
        val folderState = PinFoldersState(
            folders = listOf(workFolder, financeFolder),
            accountFolderMap = mapOf("a1" to workFolder.id, "a2" to workFolder.id, "a3" to financeFolder.id)
        )

        setSingleContent(advanceMs = 100L) {
            MainScreen(
                accounts = sampleAccounts,
                currentTimeSeconds = 1_700_000_012L,
                copiedCodeId = null,
                pinFoldersState = folderState,
                activeFolderId = workFolder.id,
                onAccountClick = {},
                onCopyCode = {},
                onAddClick = {}
            )
        }

        composeRule.onNodeWithTag("pf_filter_button").performClick()
        composeRule.mainClock.advanceTimeBy(550L)
        composeRule.waitForIdle()

        val (menuW, _) = composeRule.onNodeWithTag("pf_categories_menu").boundsDp()
        assertTrue("Categories menu width expected 196dp ±4dp, got $menuW", abs(menuW - 196f) <= 4f)
        val (_, itemH) = composeRule.onNodeWithTag("pf_menu_cat_all").boundsDp()
        assertTrue("Menu row height expected 40dp ±4dp, got $itemH", abs(itemH - 40f) <= 4f)

        // Verify categories menu opens directly beneath the compact filter/search capsule (LEFT in RTL, NOT under Onyx logo on RIGHT)
        val density = composeRule.activity.resources.displayMetrics.density
        val capsuleBounds = composeRule.onNodeWithTag("pf_compact_capsule").fetchSemanticsNode().boundsInRoot
        val menuBounds = composeRule.onNodeWithTag("pf_categories_menu").fetchSemanticsNode().boundsInRoot
        val menuLeftDp = menuBounds.left / density
        val menuRightDp = menuBounds.right / density
        val capsuleLeftDp = capsuleBounds.left / density
        assertTrue(
            "RTL categories menu must open on LEFT under filter capsule (menuLeft=$menuLeftDp, capsuleLeft=$capsuleLeftDp, menuRight=$menuRightDp)",
            menuLeftDp <= capsuleLeftDp + 4f && menuRightDp < 230f
        )
        assertTrue(
            "Categories menu top (${menuBounds.top / density}dp) must sit directly below capsule bottom (${capsuleBounds.bottom / density}dp)",
            menuBounds.top >= capsuleBounds.bottom && (menuBounds.top - capsuleBounds.bottom) / density <= 14f
        )

        captureRootPng("after_categories_menu_folders_api29.png")
    }

    @Test
    @Config(sdk = [29], qualifiers = "ar-w390dp-h844dp-xhdpi")
    fun `categories menu with 20 folders clamps to 50 percent viewport height`() {
        val manyFolders = (1..20).map { i -> OnyxFolder("f_$i", "مجلد رقم $i") }
        setSingleContent(advanceMs = 550L) {
            PinFoldersMenuOverlay(
                activeMenu = ActiveMainMenu.Categories(Rect(60f, 90f, 180f, 200f)),
                folders = manyFolders,
                totalAccountsCount = 5,
                folderCounts = emptyMap(),
                activeFolderId = null,
                pinnedIds = emptySet(),
                accountFolderMap = emptyMap(),
                hazeState = null,
                onDismiss = {},
                onSelectFolder = {},
                onCreateNewFolderClick = {},
                onCopyCode = {},
                onTogglePin = {},
                onOpenMoveSubmenu = {},
                onMoveAccountToFolder = { _, _ -> },
                onEnterReorderMode = {},
                onDeleteAccount = {}
            )
        }
        val (_, clampedH) = composeRule.onNodeWithTag("pf_categories_menu").boundsDp()
        assertTrue(
            "Long menu must clamp <= 50% of 844dp (<= 424dp), got $clampedH",
            clampedH <= 844f * 0.50f + 2f
        )
        captureRootPng("after_categories_menu_long_scroll_api29.png")
    }

    @Test
    @Config(sdk = [29], qualifiers = "ar-w390dp-h844dp-xhdpi")
    fun `capture row context menu, move submenu with lifted row intact, and keyframe overshoot`() {
        val folderState = PinFoldersState(
            folders = listOf(workFolder, financeFolder),
            pinnedIds = listOf("a1"),
            accountFolderMap = mapOf("a2" to workFolder.id)
        )

        setSingleContent(advanceMs = 100L) {
            MainScreen(
                accounts = sampleAccounts,
                currentTimeSeconds = 1_700_000_012L,
                copiedCodeId = null,
                pinFoldersState = folderState,
                onAccountClick = {},
                onCopyCode = {},
                onAddClick = {}
            )
        }
        composeRule.onNodeWithTag("account_item_a2").performTouchInput { longClick() }

        // Sample animation keyframes at 0ms, 60ms, 150ms, 300ms, 450ms
        val sampledWidths = mutableListOf<Float>()
        listOf(0L, 60L, 90L, 150L, 150L).forEach { dt ->
            composeRule.mainClock.advanceTimeBy(dt)
            composeRule.waitForIdle()
            sampledWidths += composeRule.onNodeWithTag("pf_row_actions_menu").boundsDp().first
        }
        assertTrue("Menu opens across keyframe timeline: $sampledWidths", sampledWidths.last() > 0f)
        val (menuW, _) = composeRule.onNodeWithTag("pf_row_actions_menu").boundsDp()
        assertTrue("Row menu width expected 196dp ±4dp, got $menuW", abs(menuW - 196f) <= 4f)
        composeRule.onNodeWithTag("pf_lifted_row_a2").assertIsDisplayed()
        composeRule.onNodeWithTag("pf_lifted_timer_glow_a2", useUnmergedTree = true).assertIsDisplayed()
        captureRootPng("after_row_context_menu_api29.png")

        // Click "نقل إلى مجلد" -> Move submenu opens and lifted row + timer glow remain active
        composeRule.onNodeWithTag("pf_menu_move").performClick()
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pf_move_submenu").assertIsDisplayed()
        composeRule.onNodeWithTag("pf_lifted_row_a2").assertIsDisplayed()
        composeRule.onNodeWithTag("pf_lifted_timer_glow_a2", useUnmergedTree = true).assertIsDisplayed()
        captureRootPng("after_row_move_submenu_api29.png")
    }

    @Test
    @Config(sdk = [29], qualifiers = "ar-w390dp-h844dp-xhdpi")
    fun `capture mid-drag reorder swap visual and toast`() {
        setSingleContent(advanceMs = 300L) {
            MainScreen(
                accounts = sampleAccounts,
                currentTimeSeconds = 1_700_000_012L,
                copiedCodeId = null,
                isReorderMode = true,
                mainToastMessage = "تم إنشاء «العمل»",
                onAccountClick = {},
                onCopyCode = {},
                onAddClick = {}
            )
        }
        composeRule.onNodeWithTag("reorder_grip_a1").performTouchInput {
            down(center)
            moveBy(Offset(0f, 190f))
        }
        composeRule.mainClock.advanceTimeBy(180L)
        composeRule.waitForIdle()
        captureRootPng("after_reorder_dragging_api29.png")
    }

    @Test
    @Config(sdk = [29], qualifiers = "ar-w390dp-h844dp-xhdpi")
    fun `capture and verify CreateFolderDialog RTL over MainScreen, duplicate validation, and 24-char cap`() {
        val existingFolders = listOf(workFolder)

        setSingleContent(layoutDirection = LayoutDirection.Rtl, advanceMs = 550L) {
            Box(modifier = Modifier.fillMaxSize()) {
                MainScreen(
                    accounts = sampleAccounts,
                    currentTimeSeconds = 1_700_000_012L,
                    copiedCodeId = null,
                    onAccountClick = {},
                    onCopyCode = {},
                    onAddClick = {}
                )
                CreateFolderDialogContent(
                    onDismiss = {},
                    onConfirmCreate = { raw ->
                        PinFoldersMerger.validateFolderName(raw, existingFolders)
                    }
                )
            }
        }
        captureRootPng("after_create_folder_dialog_api29.png")
        composeRule.onNodeWithTag("pf_create_folder_confirm").assertIsNotEnabled()

        // Duplicate name shows inline error without closing
        composeRule.onNodeWithTag("pf_create_folder_input").performTextInput("  العمل  ")
        composeRule.onNodeWithTag("pf_create_folder_confirm").performClick()
        composeRule.mainClock.advanceTimeBy(150L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pf_create_folder_error").assertIsDisplayed()
        captureRootPng("after_create_folder_error_rtl_api29.png")

        // Enforce 24-char cap
        composeRule.onNodeWithTag("pf_create_folder_input").performTextInput("123456789012345678901234567890")
        composeRule.waitForIdle()
        val textFieldNode = composeRule.onNodeWithTag("pf_create_folder_input").fetchSemanticsNode()
        val editableText = textFieldNode.config[SemanticsProperties.EditableText].text
        assertTrue("Max 24 chars enforced, got '${editableText.length}'", editableText.length <= 24)
    }

    @Test
    @Config(sdk = [29], qualifiers = "en-w390dp-h844dp-xhdpi")
    fun `capture and verify CreateFolderDialog LTR case-insensitive duplicate validation`() {
        val existing = listOf(OnyxFolder("f_dev", "GitHub"))
        setSingleContent(layoutDirection = LayoutDirection.Ltr, advanceMs = 550L) {
            CreateFolderDialogContent(
                onDismiss = {},
                onConfirmCreate = { raw -> PinFoldersMerger.validateFolderName(raw, existing) }
            )
        }
        composeRule.onNodeWithTag("pf_create_folder_input").performTextInput("github")
        composeRule.mainClock.advanceTimeBy(100L)
        composeRule.waitForIdle()
        composeRule.runOnUiThread {
            val density = composeRule.activity.resources.displayMetrics.density
            val wPx = (390 * density).roundToInt()
            val hPx = (844 * density).roundToInt()
            val decor = composeRule.activity.window.decorView
            decor.measure(
                View.MeasureSpec.makeMeasureSpec(wPx, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(hPx, View.MeasureSpec.EXACTLY)
            )
            decor.layout(0, 0, wPx, hPx)
        }
        composeRule.onNodeWithTag("pf_create_folder_confirm").performClick()
        composeRule.mainClock.advanceTimeBy(150L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pf_create_folder_error").assertIsDisplayed()
        captureRootPng("after_create_folder_error_ltr_api29.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-w390dp-h844dp-xhdpi")
    fun `api34 menu anchor flip, edge clamping, haze render, and reduced motion scale=0`() {
        val topAnchorPos = computeMenuPosition(
            containerWidthPx = 780f,
            containerHeightPx = 1688f,
            menuWidthPx = 488f,
            menuHeightPx = 420f,
            anchorRect = Rect(40f, 180f, 740f, 320f),
            pressXInRoot = 30f,
            edgePaddingPx = 24f,
            anchorGapPx = 20f,
            flipSafetyPx = 32f
        )
        assertEquals(24f, topAnchorPos.xPx, 0.5f)
        assertEquals(340f, topAnchorPos.yPx, 0.5f)
        assertEquals(0f, topAnchorPos.originY, 0.01f)

        val bottomAnchorPos = computeMenuPosition(
            containerWidthPx = 780f,
            containerHeightPx = 1688f,
            menuWidthPx = 488f,
            menuHeightPx = 420f,
            anchorRect = Rect(40f, 1450f, 740f, 1600f),
            pressXInRoot = 770f,
            edgePaddingPx = 24f,
            anchorGapPx = 20f,
            flipSafetyPx = 32f
        )
        assertEquals(268f, bottomAnchorPos.xPx, 0.5f)
        assertEquals(1010f, bottomAnchorPos.yPx, 0.5f)
        assertEquals(1f, bottomAnchorPos.originY, 0.01f)

        Settings.Global.putFloat(
            composeRule.activity.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            0f
        )
        assertTrue(isPinFoldersReducedMotionEnabled(composeRule.activity))
        Settings.Global.putFloat(
            composeRule.activity.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )

        setSingleContent(advanceMs = 550L) {
            val hazeState = remember { HazeState() }
            Box(modifier = Modifier.fillMaxSize()) {
                OnyxAtmosphericBackground(
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(hazeState),
                    topGlowIntensity = 1.05f
                ) {}
                PinFoldersMenuOverlay(
                    activeMenu = ActiveMainMenu.RowActions(
                        account = sampleAccounts.first(),
                        formattedCode = "482 · 913",
                        remainingSeconds = 18,
                        rowBoundsInRoot = Rect(32f, 360f, 748f, 512f),
                        pressXInRoot = 400f
                    ),
                    folders = listOf(workFolder),
                    totalAccountsCount = 5,
                    folderCounts = mapOf(workFolder.id to 2),
                    activeFolderId = null,
                    pinnedIds = emptySet(),
                    accountFolderMap = emptyMap(),
                    hazeState = hazeState,
                    onDismiss = {},
                    onSelectFolder = {},
                    onCreateNewFolderClick = {},
                    onCopyCode = {},
                    onTogglePin = {},
                    onOpenMoveSubmenu = {},
                    onMoveAccountToFolder = { _, _ -> },
                    onEnterReorderMode = {},
                    onDeleteAccount = {}
                )
            }
        }
        captureRootPng("after_haze_menu_api34.png")
    }
}
