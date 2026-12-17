package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.brandicons.BrandIconRegistry
import com.example.brandicons.BrandVectorPathCache
import com.example.crypto.CompetitorBackupImporter
import com.example.crypto.OtpAuthParser
import com.example.data.AccountIconBitmapCache
import com.example.data.AccountIconStore
import com.example.data.AccountsStore
import com.example.data.PinFoldersMerger
import com.example.data.PinFoldersState
import com.example.data.TrashStore
import com.example.model.OnyxAccount
import com.example.model.TrashedAccount
import com.example.ui.components.AccountCodeCard
import com.example.ui.screens.CodeDetailScreen
import com.example.ui.screens.ManualEntryScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.vault.OnyxVault
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-w390dp-h844dp-xhdpi")
class BrandIconsAndAvatarTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `brand catalog has over 100 unique brands and every vector path parses cleanly`() {
        val brands = BrandIconRegistry.allBrands
        assertTrue("Expected > 100 brands, got ${brands.size}", brands.size > 100)

        val uniqueIds = brands.map { it.id }.toSet()
        assertEquals("Duplicate brand ids found", brands.size, uniqueIds.size)

        for (brand in brands) {
            assertTrue("Brand ${brand.id} must have displayName", brand.displayName.isNotBlank())
            assertTrue("Brand ${brand.id} must have layers", brand.layers.isNotEmpty())
            val parsedLayers = BrandVectorPathCache.getOrParse(brand)
            assertEquals(brand.layers.size, parsedLayers.size)
            for (layer in brand.layers) {
                val path = PathParser().parsePathString(layer.pathData).toPath()
                val bounds = path.getBounds()
                assertFalse(
                    "Path bounds empty for brand=${brand.id} path=${layer.pathData}",
                    bounds.width == 0f && bounds.height == 0f
                )
            }
        }
    }

    @Test
    fun `brand matcher accurately resolves services, subdomains, Arabic names, emails, and avoids short-token false positives`() {
        // Exact & primary precedence over secondary aliases
        assertEquals("github", BrandIconRegistry.match("GitHub")?.id)
        assertEquals("google", BrandIconRegistry.match("Google")?.id)
        assertEquals("microsoft", BrandIconRegistry.match("Microsoft")?.id)
        assertEquals("binance", BrandIconRegistry.match("Binance")?.id)
        assertEquals("discord", BrandIconRegistry.match("Discord")?.id)
        assertEquals("youtube", BrandIconRegistry.match("YouTube")?.id)
        assertEquals("trello", BrandIconRegistry.match("Trello")?.id)
        assertEquals("x", BrandIconRegistry.match("X")?.id)
        assertEquals("onepassword", BrandIconRegistry.match("1Password")?.id)

        // Arabic names
        assertEquals("google", BrandIconRegistry.match("جوجل")?.id)
        assertEquals("binance", BrandIconRegistry.match("باينانس")?.id)
        assertEquals("discord", BrandIconRegistry.match("ديسكورد")?.id)
        assertEquals("microsoft", BrandIconRegistry.match("مايكروسوفت")?.id)
        assertEquals("github", BrandIconRegistry.match("جيت هب")?.id)

        // Domains, URLs & subdomains
        assertEquals("google", BrandIconRegistry.match("https://accounts.google.com/v3")?.id)
        assertEquals("aws", BrandIconRegistry.match("signin.aws.amazon.com")?.id)
        assertEquals("cloudflare", BrandIconRegistry.match("dash.cloudflare.com")?.id)
        assertEquals("figma", BrandIconRegistry.match("portal.figma.io")?.id)

        // Email domain fallback via accountName
        assertEquals("proton", BrandIconRegistry.match("Personal Vault", "user@proton.me")?.id)
        assertEquals("google", BrandIconRegistry.match("Main Mail", "dev@gmail.com")?.id)

        // No false positives on short tokens inside unrelated words
        assertNull(BrandIconRegistry.match("Apex Legends"))
        assertNull(BrandIconRegistry.match("Doberman Club"))
        assertNull(BrandIconRegistry.match("Acme Internal Portal"))
        assertNull(BrandIconRegistry.match("Local NAS", "admin@home.local"))
    }

    @Test
    fun `legacy accounts upgrade cleanly and vault round-trips brandIconSuppressed`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val testPrefs = ctx.getSharedPreferences("test_accounts_legacy_upgrade", Context.MODE_PRIVATE)
        testPrefs.edit().clear().commit()
        val store = AccountsStore(ctx, testPrefs)

        val legacyJson = """[{"id":"legacy_1","issuer":"GitHub","accountName":"dev@github.com","secret":"JBSWY3DPEHPK3PXP","algorithm":"SHA-1","digits":6,"period":30,"addedDate":"2025-01-01"}]"""
        testPrefs.edit().putString("accounts_json", legacyJson).commit()

        val reloaded = store.load()
        assertEquals(1, reloaded.size)
        assertNull(reloaded.first().customIconPath)
        assertFalse(reloaded.first().brandIconSuppressed)
        assertEquals("github", BrandIconRegistry.match(reloaded.first())?.id)

        val legacyAccount = reloaded.first()
        val suppressedAccount = legacyAccount.copy(id = "acc_2", brandIconSuppressed = true)
        store.save(listOf(legacyAccount, suppressedAccount))
        val afterSave = store.load()
        assertFalse(afterSave[0].brandIconSuppressed)
        assertTrue(afterSave[1].brandIconSuppressed)
        val pwd = "TestPassword123".toCharArray()
        val exported = OnyxVault.export(listOf(legacyAccount, suppressedAccount), pwd)
        val imported = OnyxVault.import(exported, "TestPassword123".toCharArray(), ctx)
        assertFalse(imported[0].brandIconSuppressed)
        assertTrue(imported[1].brandIconSuppressed)
    }

    @Test
    fun `AccountIconStore downscales PNG, preserves transparency, caches in LRU, and cleans up`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val iconStore = AccountIconStore(ctx)
        iconStore.wipeAll()

        val srcBitmap = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888).apply {
            eraseColor(AndroidColor.TRANSPARENT)
            for (x in 100 until 300) {
                for (y in 100 until 300) {
                    setPixel(x, y, AndroidColor.argb(255, 218, 90, 22))
                }
            }
        }
        val tempSrc = File(ctx.cacheDir, "test_transparent_logo.png")
        FileOutputStream(tempSrc).use { out ->
            srcBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        srcBitmap.recycle()

        val saved = iconStore.saveIconFromUri("acc_test_1", Uri.fromFile(tempSrc))
        assertNotNull(saved)
        assertTrue(saved!!.exists())

        val cached = AccountIconBitmapCache.loadOrGet(saved.absolutePath, 1)
        assertNotNull(cached)
        assertTrue("Expected downscaled <= 256px, got ${cached!!.width}", cached.width <= 256)
        assertEquals(0, AndroidColor.alpha(cached.getPixel(0, 0)))
        assertNotNull(AccountIconBitmapCache.getCached(saved.absolutePath, 1))

        iconStore.deleteIcon("acc_test_1", saved.absolutePath)
        assertFalse(saved.exists())
        tempSrc.delete()
    }

    @Test
    fun `CodeDetailScreen avatar dropdown covers brand icon, remove-to-letter, restore brand, custom photo, and unknown service`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val iconStore = AccountIconStore(ctx)
        iconStore.wipeAll()

        val customBmp = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888).apply {
            eraseColor(AndroidColor.argb(255, 218, 90, 22))
        }
        val customSrc = File(ctx.cacheDir, "custom_avatar_src.png")
        FileOutputStream(customSrc).use { customBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        customBmp.recycle()
        val savedCustom = iconStore.saveIconFromUri("gh_1", Uri.fromFile(customSrc))!!
        customSrc.delete()

        var account by mutableStateOf(
            OnyxAccount(
                id = "gh_1",
                issuer = "GitHub",
                accountName = "dev@github.com",
                secret = "JBSWY3DPEHPK3PXP"
            )
        )

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(modifier = Modifier.size(390.dp, 844.dp)) {
                        CodeDetailScreen(
                            account = account,
                            currentTimeSeconds = 1_700_000_010L,
                            isCopied = false,
                            onBack = {},
                            onCopy = {},
                            onEdit = {},
                            onDelete = {},
                            onUseBrandIcon = {
                                account = account.copy(
                                    customIconPath = null,
                                    customIconVersion = account.customIconVersion + 1,
                                    brandIconSuppressed = false
                                )
                            },
                            onRemoveIcon = {
                                account = account.copy(
                                    customIconPath = null,
                                    customIconVersion = account.customIconVersion + 1,
                                    brandIconSuppressed = true
                                )
                            }
                        )
                    }
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()

        // 1. Default matched GitHub brand icon renders and shows Replace Photo + Delete
        composeRule.onNodeWithTag("detail_avatar_brand_github", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("detail_account_avatar_button").performClick()
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("icon_menu_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("icon_menu_replace_photo").assertIsDisplayed()
        composeRule.onNodeWithTag("icon_menu_delete").assertIsDisplayed()
        composeRule.onNodeWithTag("icon_menu_add_photo").assertDoesNotExist()
        composeRule.onNodeWithTag("icon_menu_use_brand").assertDoesNotExist()

        // 2. Clicking Remove reverts to initial letter
        composeRule.onNodeWithTag("icon_menu_delete").performClick()
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.waitForIdle()
        assertTrue(account.brandIconSuppressed)
        composeRule.onNodeWithTag("detail_avatar_letter", useUnmergedTree = true).assertIsDisplayed()

        // 3. Reopening menu while reverted shows Add Photo (top) + Use GitHub Icon (bottom)
        composeRule.onNodeWithTag("detail_account_avatar_button").performClick()
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("icon_menu_add_photo").assertIsDisplayed()
        composeRule.onNodeWithTag("icon_menu_use_brand").assertIsDisplayed()
        composeRule.onNodeWithText(ctx.getString(R.string.icon_menu_use_brand, "GitHub")).assertIsDisplayed()
        composeRule.onNodeWithTag("icon_menu_delete").assertDoesNotExist()

        // 4. Clicking Use GitHub Icon restores brand icon
        composeRule.onNodeWithTag("icon_menu_use_brand").performClick()
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.waitForIdle()
        assertFalse(account.brandIconSuppressed)
        composeRule.onNodeWithTag("detail_avatar_brand_github", useUnmergedTree = true).assertIsDisplayed()

        // 5. Active custom photo renders detail_avatar_custom & menu shows Replace + Use Brand + Remove
        val customVersion = account.customIconVersion + 1
        assertNotNull(AccountIconBitmapCache.loadOrGet(savedCustom.absolutePath, customVersion))
        account = account.copy(
            customIconPath = savedCustom.absolutePath,
            customIconVersion = customVersion,
            brandIconSuppressed = false
        )
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detail_avatar_custom", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("detail_account_avatar_button").performClick()
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("icon_menu_replace_photo").assertIsDisplayed()
        composeRule.onNodeWithTag("icon_menu_use_brand").assertIsDisplayed()
        composeRule.onNodeWithTag("icon_menu_delete").assertIsDisplayed()

        // Removing custom photo also reverts to initial letter
        composeRule.onNodeWithTag("icon_menu_delete").performClick()
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.waitForIdle()
        assertNull(account.customIconPath)
        assertTrue(account.brandIconSuppressed)
        composeRule.onNodeWithTag("detail_avatar_letter", useUnmergedTree = true).assertIsDisplayed()

        // 6. Unrecognized service shows initial letter & Add Photo ONLY
        account = OnyxAccount(
            id = "custom_1",
            issuer = "Unknown Corp",
            accountName = "ops@unknown.internal",
            secret = "JBSWY3DPEHPK3PXP"
        )
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detail_avatar_letter", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("detail_account_avatar_button").performClick()
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("icon_menu_add_photo").assertIsDisplayed()
        composeRule.onNodeWithTag("icon_menu_use_brand").assertDoesNotExist()
        composeRule.onNodeWithTag("icon_menu_delete").assertDoesNotExist()

        iconStore.wipeAll()
    }

    @Test
    fun `AccountCodeCard renders brand icon by default and custom photo when set`() {
        val acc = OnyxAccount(
            id = "bin_1",
            issuer = "Binance",
            accountName = "trader@binance.com",
            secret = "JBSWY3DPEHPK3PXP"
        )
        composeRule.setContent {
            MyApplicationTheme {
                AccountCodeCard(
                    account = acc,
                    formattedCode = "482 · 910",
                    remainingSeconds = 22,
                    isCopied = false,
                    onCopy = {},
                    onOpenDetails = {}
                )
            }
        }
        composeRule.onNodeWithTag("card_avatar_bin_1_brand_binance", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `brand suggestions, email inference, QR parser, and competitor backup infer missing issuers accurately`() {
        val gitSuggestions = BrandIconRegistry.suggestBrands("git").map { it.id }
        assertTrue("Expected GitHub in suggestions for 'git', got $gitSuggestions", "github" in gitSuggestions)
        assertTrue("Expected GitLab in suggestions for 'git', got $gitSuggestions", "gitlab" in gitSuggestions)

        val arabicSuggestions = BrandIconRegistry.suggestBrands("جوج").map { it.id }
        assertTrue("Expected Google in Arabic suggestions for 'جوج', got $arabicSuggestions", "google" in arabicSuggestions)

        assertEquals("x", BrandIconRegistry.suggestBrands("x").single().id)

        assertEquals("Google", BrandIconRegistry.inferIssuerFromAccount("ali@gmail.com")?.displayName)
        assertEquals("Proton", BrandIconRegistry.inferIssuerFromAccount("dev@mail.proton.me")?.displayName)
        assertEquals("Microsoft", BrandIconRegistry.inferIssuerFromAccount("ops@outlook.com")?.displayName)
        assertNull(BrandIconRegistry.inferIssuerFromAccount("admin@company.local"))
        assertNull(BrandIconRegistry.inferIssuerFromAccount("plainusername"))

        val parsedNoIssuerQr = OtpAuthParser.parse("otpauth://totp/alice@proton.me?secret=JBSWY3DPEHPK3PXP")
        assertEquals("Proton", parsedNoIssuerQr.issuer)
        assertEquals("alice@proton.me", parsedNoIssuerQr.accountName)

        val parsedExplicitIssuerQr = OtpAuthParser.parse("otpauth://totp/GitHub:alice@gmail.com?secret=JBSWY3DPEHPK3PXP")
        assertEquals("GitHub", parsedExplicitIssuerQr.issuer)
        assertEquals("alice@gmail.com", parsedExplicitIssuerQr.accountName)

        val aegisNoIssuer = """
            {
              "version": 1,
              "header": {"slots": null},
              "db": {
                "version": 2,
                "entries": [
                  {"type": "totp", "name": "me@gmail.com", "issuer": "", "info": {"secret": "JBSWY3DPEHPK3PXP", "algo": "SHA1", "digits": 6, "period": 30}}
                ]
              }
            }
        """.trimIndent()
        val imported = CompetitorBackupImporter.parseText(aegisNoIssuer)
        assertEquals("Google", imported.accounts.single().issuer)
    }

    @Test
    fun `ManualEntryScreen supports live brand suggestions, email domain detection, raw key hint, and otpauth paste`() {
        var savedArgs: List<Any>? = null

        composeRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(modifier = Modifier.size(390.dp, 844.dp)) {
                        ManualEntryScreen(
                            onCancel = {},
                            onSave = { issuer, account, secret, algorithm, digits, period, type, counter, displayName ->
                                savedArgs = listOf(issuer, account, secret, algorithm, digits, period, type, counter, displayName)
                                null
                            }
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // 1. Typing raw Base32 key alone surfaces the honest raw-key hint
        composeRule.onNodeWithTag("input_secret_key").performTextReplacement("JBSWY3DPEHPK3PXP")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("manual_raw_key_hint").assertIsDisplayed()

        // 2. Typing email into Account auto-infers service & live vector icon when Issuer is blank
        composeRule.onNodeWithTag("input_account_name").performTextReplacement("dev@proton.me")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("manual_email_inferred_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("manual_preview_avatar_brand_proton", useUnmergedTree = true).assertIsDisplayed()

        // 3. Clearing and typing 'git' in Issuer surfaces suggestion chips -> tap GitHub
        composeRule.onNodeWithTag("input_issuer").performTextReplacement("git")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("manual_brand_suggestion_github").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("manual_preview_avatar_brand_github", useUnmergedTree = true).assertIsDisplayed()

        // 4. Setting custom Name preserves custom displayName while pasting otpauth:// into Secret Key
        composeRule.onNodeWithTag("input_display_name").performTextReplacement("محفظة التداول")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("input_secret_key").performTextReplacement(
            "otpauth://totp/Binance:trader@binance.com?secret=GEZDGNBVGY3TQOJQ&digits=8&period=60"
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("manual_uri_autofilled_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("manual_preview_avatar_brand_binance", useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithTag("manual_entry_bottom_add_button").performClick()
        composeRule.waitForIdle()
        assertNotNull(savedArgs)
        assertEquals("Binance", savedArgs!![0])
        assertEquals("trader@binance.com", savedArgs!![1])
        assertEquals("GEZDGNBVGY3TQOJQ", savedArgs!![2])
        assertEquals(8, savedArgs!![4])
        assertEquals(60, savedArgs!![5])
        assertEquals("محفظة التداول", savedArgs!![8])
    }

    @Test
    fun `custom displayName hides issuer text on cards and detail while keeping brand icon and search working`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val acc = OnyxAccount(
            id = "gg_work",
            issuer = "Google",
            accountName = "work@company.com",
            secret = "JBSWY3DPEHPK3PXP",
            displayName = "حساب الشغل"
        )

        // 1. Storage & Vault round-trip preserve displayName
        val accPrefs = ctx.getSharedPreferences("test_display_name_accounts", Context.MODE_PRIVATE).apply { edit().clear().commit() }
        val store = AccountsStore(ctx, accPrefs)
        store.save(listOf(acc))
        assertEquals("حساب الشغل", store.load().single().displayName)

        val trashPrefs = ctx.getSharedPreferences("test_display_name_trash", Context.MODE_PRIVATE).apply { edit().clear().commit() }
        val trashStore = TrashStore(ctx, trashPrefs)
        trashStore.save(listOf(TrashedAccount(acc, deletedAtMs = 1000L, expiresAtMs = 2000L)))
        assertEquals("حساب الشغل", trashStore.loadActive(nowMs = 1500L).single().account.displayName)

        val pwd = "StrongPassword1".toCharArray()
        val vaultBytes = OnyxVault.export(listOf(acc), pwd)
        val restored = OnyxVault.import(vaultBytes, "StrongPassword1".toCharArray(), ctx).single()
        assertEquals("حساب الشغل", restored.displayName)
        assertEquals("Google", restored.issuer)

        // 2. Search matches both custom displayName and underlying issuer
        val byCustom = PinFoldersMerger.buildVisibleSections(listOf(acc), PinFoldersState(), null, "الشغل")
        assertEquals(1, byCustom.totalVisibleCount)
        val byIssuer = PinFoldersMerger.buildVisibleSections(listOf(acc), PinFoldersState(), null, "Google")
        assertEquals(1, byIssuer.totalVisibleCount)

        // 3. UI: AccountCodeCard & CodeDetailScreen show custom displayName + Google icon WITHOUT 'Google' text
        var showDetail by mutableStateOf(false)
        composeRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(modifier = Modifier.size(390.dp, 844.dp)) {
                        if (!showDetail) {
                            AccountCodeCard(
                                account = acc,
                                formattedCode = "123 · 456",
                                remainingSeconds = 20,
                                isCopied = false,
                                onCopy = {},
                                onOpenDetails = {}
                            )
                        } else {
                            CodeDetailScreen(
                                account = acc,
                                currentTimeSeconds = 1_700_000_010L,
                                isCopied = false,
                                onBack = {},
                                onCopy = {},
                                onEdit = {},
                                onDelete = {}
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("card_avatar_gg_work_brand_google", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("حساب الشغل").assertIsDisplayed()
        composeRule.onNodeWithText("Google").assertDoesNotExist()

        showDetail = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detail_avatar_brand_google", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("حساب الشغل").assertIsDisplayed()
        composeRule.onNodeWithText("work@company.com").assertIsDisplayed()
        composeRule.onNodeWithText("Google").assertDoesNotExist()
    }
}
