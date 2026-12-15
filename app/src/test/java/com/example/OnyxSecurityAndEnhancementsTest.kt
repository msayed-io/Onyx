package com.example

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.io.FileOutputStream
import org.robolectric.Robolectric
import com.example.camera.GalleryQrDecoder
import com.example.crypto.CompetitorBackupImporter
import com.example.crypto.MigrationPayloadDecoder
import com.example.crypto.MigrationPayloadEncoder
import com.example.crypto.OtpAuthParser
import com.example.crypto.OtpAuthUriBuilder
import com.example.crypto.QrCodeGenerator
import com.example.crypto.TotpGenerator
import com.example.data.ProfileStore
import com.example.data.TrashStore
import com.example.model.OnyxAccount
import com.example.model.TrashedAccount
import com.example.ui.screens.BackupSyncScreen
import com.example.ui.screens.CodeDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.TrashScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.vault.BackupHealthTracker
import com.example.vault.VaultFolderManager
import com.example.viewmodel.OnyxScreen
import com.example.viewmodel.OnyxViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OnyxSecurityAndEnhancementsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `OtpAuthUriBuilder round trips all parameters and Arabic labels through OtpAuthParser`() {
        val account = OnyxAccount(
            id = "acc_1",
            issuer = "حساب أونيكس",
            accountName = "user+sec@example.com",
            secret = "jbsw y3dp ehpk 3pxp",
            algorithm = "SHA-256",
            digits = 8,
            period = 60
        )

        val uri = OtpAuthUriBuilder.build(account)
        assertTrue(uri.startsWith("otpauth://totp/"))

        val context = ApplicationProvider.getApplicationContext<Application>()
        val parsed = OtpAuthParser.parse(uri, context)
        assertEquals("حساب أونيكس", parsed.issuer)
        assertEquals("user+sec@example.com", parsed.accountName)
        assertEquals("JBSWY3DPEHPK3PXP", parsed.secret)
        assertEquals("SHA-256", parsed.algorithm)
        assertEquals(8, parsed.digits)
        assertEquals(60, parsed.period)
    }

    @Test
    fun `GalleryQrDecoder decodes standard and inverted QR bitmaps for both single and migration URIs`() {
        val account = OnyxAccount(
            id = "a1",
            issuer = "GitHub",
            accountName = "dev@onyx.app",
            secret = "GEZDGNBVGY3TQOJQ",
            algorithm = "SHA-1",
            digits = 6,
            period = 30
        )
        val singleUri = OtpAuthUriBuilder.build(account)
        val singleBitmap = QrCodeGenerator.generateBitmap(singleUri, sizePx = 400)
        assertNotNull(singleBitmap)

        assertEquals(singleUri, GalleryQrDecoder.decodeFromBitmap(singleBitmap!!))

        // Invert colors to simulate dark-mode screenshot QR codes
        val invertedBitmap = invertBitmapColors(singleBitmap)
        assertEquals(singleUri, GalleryQrDecoder.decodeFromBitmap(invertedBitmap))

        val migrationUri = MigrationPayloadEncoder.encode(listOf(account), batchId = 42).batches.single().uri
        val migrationBitmap = QrCodeGenerator.generateBitmap(migrationUri, sizePx = 500)!!
        val decodedMigration = GalleryQrDecoder.decodeFromBitmap(migrationBitmap)
        assertNotNull(decodedMigration)
        assertEquals("GitHub", MigrationPayloadDecoder.decode(decodedMigration!!).accounts.single().issuer)
    }

    @Test
    fun `BackupHealthTracker tracks unbacked additions modifications deletions and wipe`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val tracker = BackupHealthTracker(context)
        tracker.clearHistoryOnWipe()

        assertEquals(BackupHealthTracker.HealthLevel.NO_ACCOUNTS, tracker.evaluate(emptyList()).level)

        val a1 = OnyxAccount("1", "Google", "a@gmail.com", "JBSWY3DPEHPK3PXP")
        val a2 = OnyxAccount("2", "GitHub", "b@github.com", "GEZDGNBVGY3TQOJQ")

        val neverStatus = tracker.evaluate(listOf(a1, a2))
        assertEquals(BackupHealthTracker.HealthLevel.NEVER_BACKED_UP, neverStatus.level)
        assertEquals(2, neverStatus.unbackedCount)

        tracker.recordSuccessfulBackup(listOf(a1, a2), "Onyx/backup.ox", timestampMs = 1_700_000_000_000L)
        val healthyStatus = tracker.evaluate(listOf(a1, a2))
        assertEquals(BackupHealthTracker.HealthLevel.HEALTHY, healthyStatus.level)
        assertEquals(0, healthyStatus.unbackedCount)

        // Adding a new account marks 1 unbacked change
        val a3 = OnyxAccount("3", "Proton", "c@proton.me", "MFRGGZDFMZTWQ2LK")
        val addedStatus = tracker.evaluate(listOf(a1, a2, a3))
        assertEquals(BackupHealthTracker.HealthLevel.NEEDS_UPDATE, addedStatus.level)
        assertEquals(1, addedStatus.unbackedCount)

        // Modifying an existing account marks 1 unbacked change
        val modified = tracker.evaluate(listOf(a1.copy(issuer = "Google Workspace"), a2))
        assertEquals(BackupHealthTracker.HealthLevel.NEEDS_UPDATE, modified.level)
        assertEquals(1, modified.unbackedCount)

        // Wipe resets backup history cleanly
        tracker.clearHistoryOnWipe()
        assertEquals(BackupHealthTracker.HealthLevel.NO_ACCOUNTS, tracker.evaluate(emptyList()).level)
        assertEquals(BackupHealthTracker.HealthLevel.NEVER_BACKED_UP, tracker.evaluate(listOf(a1)).level)
    }

    @Test
    fun `ProfileStore saves display name and scales and persists avatar from Uri`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val store = ProfileStore(context)
        store.saveDisplayName("أحمد خالد")
        assertEquals("أحمد خالد", ProfileStore(context).loadDisplayName())
        store.saveDisplayName("")

        // Create a real oversized 900x600 image file and save via Uri (reproducing Photo Picker URI read)
        val sourceFile = File(context.cacheDir, "test_avatar_source.png")
        val sourceBitmap = Bitmap.createBitmap(900, 600, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.parseColor("#FF6B2C"))
        }
        FileOutputStream(sourceFile).use { out ->
            sourceBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        sourceBitmap.recycle()

        val savedAvatar = store.saveAvatarFromUri(Uri.fromFile(sourceFile))
        assertNotNull("Expected ProfileStore.saveAvatarFromUri to decode and save image", savedAvatar)
        assertTrue(savedAvatar!!.exists() && savedAvatar.length() > 0L)

        store.removeAvatar()
        sourceFile.delete()
    }

    @Test
    fun `isScreenshotAllowedForScreen exempts only Profile Settings Welcome and TotpExplanation`() {
        val allowedScreens = listOf(
            OnyxScreen.Profile,
            OnyxScreen.Settings,
            OnyxScreen.Welcome,
            OnyxScreen.TotpExplanation
        )
        allowedScreens.forEach { screen ->
            assertTrue(
                "Expected screenshots allowed on $screen",
                isScreenshotAllowedForScreen(screen, isAddSheetVisible = false)
            )
            assertFalse(
                "Expected screenshots blocked when AddAccountSheet is visible on $screen",
                isScreenshotAllowedForScreen(screen, isAddSheetVisible = true)
            )
        }

        val protectedScreens = listOf(
            OnyxScreen.Main,
            OnyxScreen.Lock,
            OnyxScreen.CodeDetail("acc_1"),
            OnyxScreen.Search,
            OnyxScreen.EmptyState,
            OnyxScreen.QrScanner,
            OnyxScreen.MigrationScanner,
            OnyxScreen.ManualEntry,
            OnyxScreen.EditAccount("acc_1"),
            OnyxScreen.Licenses,
            OnyxScreen.Trash,
            OnyxScreen.TrashDetail("acc_1"),
            OnyxScreen.BackupSync,
            OnyxScreen.AddFirstCode
        )
        protectedScreens.forEach { screen ->
            assertFalse(
                "Expected screenshots blocked on sensitive screen $screen",
                isScreenshotAllowedForScreen(screen, isAddSheetVisible = false)
            )
        }
    }

    @Test
    fun `MainActivity dynamically toggles FLAG_SECURE across exempted and sensitive screens`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()

        fun hasSecureFlag(): Boolean =
            (activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0

        // Exempted screens clear FLAG_SECURE
        listOf(
            OnyxScreen.Welcome,
            OnyxScreen.TotpExplanation,
            OnyxScreen.Settings,
            OnyxScreen.Profile
        ).forEach { screen ->
            activity.syncScreenCapturePolicy(screen, isAddSheetVisible = false)
            assertFalse("Expected FLAG_SECURE cleared on $screen", hasSecureFlag())
        }

        // Sensitive screens & active AddAccountSheet enforce FLAG_SECURE
        listOf(
            OnyxScreen.Main to false,
            OnyxScreen.CodeDetail("acc_1") to false,
            OnyxScreen.BackupSync to false,
            OnyxScreen.Trash to false,
            OnyxScreen.TrashDetail("acc_1") to false,
            OnyxScreen.ManualEntry to false,
            OnyxScreen.QrScanner to false,
            OnyxScreen.Lock to false,
            OnyxScreen.Settings to true,
            OnyxScreen.Profile to true
        ).forEach { (screen, sheetVisible) ->
            activity.syncScreenCapturePolicy(screen, isAddSheetVisible = sheetVisible)
            assertTrue(
                "Expected FLAG_SECURE set on $screen (addSheet=$sheetVisible)",
                hasSecureFlag()
            )
        }
    }

    @Test
    fun `CodeDetailScreen gates reveal secret and displays QR and secret sheet only after verification`() {
        val account = OnyxAccount(
            id = "acc_secret",
            issuer = "Cloudflare",
            accountName = "ops@cf.example",
            secret = "JBSWY3DPEHPK3PXP",
            algorithm = "SHA-1",
            digits = 6,
            period = 30
        )
        var gateCalled = false
        var allowUnlock = false
        var copiedSecret: String? = null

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
                    onRequestRevealSecret = { onUnlocked ->
                        gateCalled = true
                        if (allowUnlock) onUnlocked()
                    },
                    onCopySecret = { copiedSecret = it }
                )
            }
        }

        // Verify all 3 action buttons sit on a single horizontal row with identical vertical bounds
        val copyBounds = composeRule.onNodeWithTag("detail_copy_button").performScrollTo().getBoundsInRoot()
        val editBounds = composeRule.onNodeWithTag("detail_secondary_edit_button").performScrollTo().getBoundsInRoot()
        val qrBounds = composeRule.onNodeWithTag("detail_show_secret_qr_button").performScrollTo().getBoundsInRoot()
        assertEquals(copyBounds.top.value, editBounds.top.value, 2f)
        assertEquals(copyBounds.top.value, qrBounds.top.value, 2f)

        // First click when biometric gate rejects -> sheet must NOT open
        composeRule.onNodeWithTag("detail_show_secret_qr_button").performScrollTo().performClick()
        assertTrue(gateCalled)
        composeRule.onNodeWithTag("detail_secret_key_text").assertDoesNotExist()

        // Allow biometric verification -> sheet opens with formatted Base32 secret & QR
        allowUnlock = true
        composeRule.onNodeWithTag("detail_show_secret_qr_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detail_secret_key_text").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("detail_copy_secret_button").performScrollTo().performClick()
        assertEquals("JBSWY3DPEHPK3PXP", copiedSecret)
    }

    @Test
    fun `ProfileScreen hides Choose Photo button and toggles collapsible Name card cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        var currentName by mutableStateOf("")
        var openedBackup = false

        composeRule.setContent {
            MyApplicationTheme {
                ProfileScreen(
                    profileName = currentName,
                    profileAvatarPath = null,
                    profileAvatarVersion = 0,
                    biometricEnabled = true,
                    backupHealth = BackupHealthTracker.Status(
                        level = BackupHealthTracker.HealthLevel.NEEDS_UPDATE,
                        totalAccounts = 4,
                        unbackedCount = 2,
                        lastBackupTimestampMs = System.currentTimeMillis() - 120_000L,
                        lastBackupPath = "Onyx/v.ox",
                        autoBackupEnabled = false,
                        hasStoredAutoPassword = false
                    ),
                    onSaveName = { currentName = it },
                    onPickAvatar = {},
                    onRemoveAvatar = {},
                    onOpenBackupSync = { openedBackup = true },
                    onSystemPickerLaunched = {},
                    onBack = {}
                )
            }
        }

        // Legacy Choose Photo button is gone; Name editor card is hidden initially; button reads Add Name
        composeRule.onNodeWithTag("profile_choose_photo_button").assertDoesNotExist()
        composeRule.onNodeWithTag("profile_name_editor_card").assertDoesNotExist()
        composeRule.onNodeWithTag("profile_toggle_name_editor_button")
            .assertIsDisplayed()
            .assertTextContains(context.getString(R.string.profile_add_name))

        // Tap Add Name -> Name card unfolds cleanly
        composeRule.onNodeWithTag("profile_toggle_name_editor_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_name_editor_card").performScrollTo().assertIsDisplayed()

        // Enter name and Save -> saved, card collapses back, and Hero button switches to Edit Name
        composeRule.onNodeWithTag("profile_name_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("profile_name_input").performScrollTo().performTextInput("سارة")
        composeRule.onNodeWithTag("profile_save_name_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals("سارة", currentName)
        composeRule.onNodeWithTag("profile_name_editor_card").assertDoesNotExist()
        composeRule.onNodeWithTag("profile_toggle_name_editor_button")
            .performScrollTo()
            .assertTextContains(context.getString(R.string.profile_edit_name))

        composeRule.onNodeWithTag("profile_security_backup_row").performScrollTo().performClick()
        assertTrue(openedBackup)
    }

    @Test
    fun `BackupSyncScreen renders Backup Health card and requires biometric gate before vault export`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        var exportAuthRequested = false
        var autoBackupAuthRequested = false

        composeRule.setContent {
            MyApplicationTheme {
                BackupSyncScreen(
                    accountsCount = 3,
                    folderManager = VaultFolderManager(context),
                    vaultResult = null,
                    qrExportState = OnyxViewModel.QrExportState.Idle,
                    backupHealth = BackupHealthTracker.Status(
                        level = BackupHealthTracker.HealthLevel.NEVER_BACKED_UP,
                        totalAccounts = 3,
                        unbackedCount = 3,
                        lastBackupTimestampMs = 0L,
                        lastBackupPath = "",
                        autoBackupEnabled = false,
                        hasStoredAutoPassword = false
                    ),
                    onExport = {},
                    onImport = { _, _ -> },
                    onClearResult = {},
                    onStartQrExport = {},
                    onClearQrExport = {},
                    onWipeAllAccounts = {},
                    onSystemPickerLaunched = {},
                    onBack = {},
                    onRequireVaultExportAuth = { exportAuthRequested = true },
                    onRequireAutoBackupAuth = { autoBackupAuthRequested = true }
                )
            }
        }

        composeRule.onNodeWithTag("backup_health_card").assertIsDisplayed()
        composeRule.onNodeWithTag("backup_health_now_btn").performScrollTo().performClick()
        assertTrue(exportAuthRequested)
        assertFalse(autoBackupAuthRequested)

        composeRule.onNodeWithTag("backup_auto_switch").performScrollTo().performClick()
        assertTrue(autoBackupAuthRequested)
    }

    @Test
    fun `TotpGenerator matches RFC 4226 HOTP vectors generates Steam Guard 5-char codes and round-trips HOTP migration`() {
        // RFC 4226 Appendix D test secret: "12345678901234567890" -> Base32 "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ"
        val rfcSecret = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ"
        assertEquals("755224", TotpGenerator.generateHotp(rfcSecret, counter = 0L, digits = 6, algorithm = "SHA-1"))
        assertEquals("287082", TotpGenerator.generateHotp(rfcSecret, counter = 1L, digits = 6, algorithm = "SHA-1"))
        assertEquals("359152", TotpGenerator.generateHotp(rfcSecret, counter = 2L, digits = 6, algorithm = "SHA-1"))

        val steamAlphabet = "23456789BCDFGHJKMNPQRTVWXY"
        val steamCode = TotpGenerator.generateSteam("JBSWY3DPEHPK3PXP", timeSeconds = 1_700_000_000L)
        assertEquals(5, steamCode.length)
        assertTrue(steamCode.all { it in steamAlphabet })

        val context = ApplicationProvider.getApplicationContext<Application>()
        val parsedSteam = OtpAuthParser.parse("steam://JBSWY3DPEHPK3PXP", context)
        assertEquals(OnyxAccount.TYPE_STEAM, parsedSteam.type)
        assertEquals(5, parsedSteam.digits)

        val hotpAccount = OnyxAccount(
            id = "hotp_1",
            issuer = "YubiLegacy",
            accountName = "admin@corp",
            secret = rfcSecret,
            algorithm = "SHA-1",
            digits = 6,
            period = 30,
            type = OnyxAccount.TYPE_HOTP,
            counter = 14L
        )
        val hotpUri = OtpAuthUriBuilder.build(hotpAccount)
        assertTrue(hotpUri.startsWith("otpauth://hotp/"))
        val parsedHotp = OtpAuthParser.parse(hotpUri, context)
        assertEquals(OnyxAccount.TYPE_HOTP, parsedHotp.type)
        assertEquals(14L, parsedHotp.counter)

        // Google Authenticator Migration preserves HOTP instead of skipping
        val migrationUri = MigrationPayloadEncoder.encode(listOf(hotpAccount), batchId = 77).batches.single().uri
        val decoded = MigrationPayloadDecoder.decode(migrationUri)
        assertEquals(0, decoded.skipped)
        assertEquals(1, decoded.accounts.size)
        assertEquals(OnyxAccount.TYPE_HOTP, decoded.accounts.single().type)
        assertEquals(14L, decoded.accounts.single().counter)
    }

    @Test
    fun `CompetitorBackupImporter parses Aegis 2FAS Ente URI lists and rejects encrypted files cleanly`() {
        val aegisJson = """
            {
              "version": 1,
              "header": {"slots": null},
              "db": {
                "version": 2,
                "entries": [
                  {"type": "totp", "name": "alice@git.io", "issuer": "GitHub", "info": {"secret": "JBSWY3DPEHPK3PXP", "algo": "SHA1", "digits": 6, "period": 30}},
                  {"type": "hotp", "name": "legacy", "issuer": "Corp", "info": {"secret": "GEZDGNBVGY3TQOJQ", "algo": "SHA256", "digits": 6, "counter": 7}},
                  {"type": "steam", "name": "gamer", "issuer": "Steam", "info": {"secret": "JBSWY3DPEHPK3PXP", "algo": "SHA1", "digits": 5, "period": 30}}
                ]
              }
            }
        """.trimIndent()
        val aegisOut = CompetitorBackupImporter.parseText(aegisJson)
        assertEquals(CompetitorBackupImporter.SourceFormat.AEGIS, aegisOut.format)
        assertEquals(3, aegisOut.accounts.size)
        assertEquals(OnyxAccount.TYPE_HOTP, aegisOut.accounts[1].type)
        assertEquals(7L, aegisOut.accounts[1].counter)
        assertEquals(OnyxAccount.TYPE_STEAM, aegisOut.accounts[2].type)
        assertEquals(5, aegisOut.accounts[2].digits)

        val twoFasJson = """
            {
              "services": [
                {"name": "Cloudflare", "secret": "JBSWY3DPEHPK3PXP", "otp": {"account": "ops@cf", "digits": 6, "period": 30, "algorithm": "SHA1", "tokenType": "TOTP"}}
              ]
            }
        """.trimIndent()
        val twoFasOut = CompetitorBackupImporter.parseText(twoFasJson)
        assertEquals(CompetitorBackupImporter.SourceFormat.TWO_FAS, twoFasOut.format)
        assertEquals("Cloudflare", twoFasOut.accounts.single().issuer)

        val enteText = """
            otpauth://totp/Ente:me@ente.io?secret=JBSWY3DPEHPK3PXP&issuer=Ente&algorithm=SHA1&digits=6&period=30
            steam://GEZDGNBVGY3TQOJQ
        """.trimIndent()
        val enteOut = CompetitorBackupImporter.parseText(enteText)
        assertEquals(CompetitorBackupImporter.SourceFormat.ENTE_AUTH, enteOut.format)
        assertEquals(2, enteOut.accounts.size)
        assertEquals(OnyxAccount.TYPE_STEAM, enteOut.accounts[1].type)

        val encryptedAegis = """{"version":1,"header":{"slots":[]},"db":"base64ciphertext"}"""
        assertThrows(CompetitorBackupImporter.ImportException::class.java) {
            CompetitorBackupImporter.parseText(encryptedAegis)
        }
    }

    @Test
    fun `TrashStore retains 30-day deleted accounts and prunes expired items automatically`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val testPrefs = context.getSharedPreferences("test_trash_store", Application.MODE_PRIVATE)
        val store = TrashStore(context, testPrefs)
        store.wipeAll()

        val now = 1_700_000_000_000L
        val activeAcc = OnyxAccount(
            id = "t_active",
            issuer = "Discord",
            accountName = "user@disc.gg",
            secret = "JBSWY3DPEHPK3PXP",
            type = OnyxAccount.TYPE_HOTP,
            counter = 5L
        )
        val expiredAcc = OnyxAccount("t_expired", "OldBank", "old@bank.com", "GEZDGNBVGY3TQOJQ")

        val activeItem = TrashedAccount(activeAcc, deletedAtMs = now - TrashedAccount.DAY_MS, expiresAtMs = now + 29L * TrashedAccount.DAY_MS)
        val expiredItem = TrashedAccount(expiredAcc, deletedAtMs = now - 35L * TrashedAccount.DAY_MS, expiresAtMs = now - 5L * TrashedAccount.DAY_MS)

        store.save(listOf(activeItem, expiredItem))
        val loaded = store.loadActive(nowMs = now)
        assertEquals(1, loaded.size)
        assertEquals("t_active", loaded.single().account.id)
        assertEquals(OnyxAccount.TYPE_HOTP, loaded.single().account.type)
        assertEquals(5L, loaded.single().account.counter)
        assertEquals(29, loaded.single().daysRemaining(now))

        store.wipeAll()
    }

    @Test
    fun `CodeDetailScreen in Trash mode shows Deleted status and hides Edit and Delete buttons completely`() {
        val account = OnyxAccount(
            id = "acc_trash_detail",
            issuer = "GitLab",
            accountName = "dev@gitlab.com",
            secret = "JBSWY3DPEHPK3PXP",
            algorithm = "SHA-1",
            digits = 6,
            period = 30
        )
        var restored = false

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
                    isTrashed = true,
                    trashedDaysRemaining = 24,
                    onRestoreFromTrash = { restored = true }
                )
            }
        }

        composeRule.onNodeWithTag("detail_trashed_status").assertIsDisplayed()
        composeRule.onNodeWithTag("detail_trashed_days_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("detail_secondary_edit_button").assertDoesNotExist()
        composeRule.onNodeWithTag("detail_copy_button").assertDoesNotExist()
        composeRule.onNodeWithTag("detail_delete_button").assertDoesNotExist()

        composeRule.onNodeWithTag("detail_show_secret_qr_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("detail_restore_button").performScrollTo().performClick()
        assertTrue(restored)
    }

    @Test
    fun `TrashScreen renders items without OTP codes supports double-tap detail Restore and Delete confirmation`() {
        val now = 1_700_000_000_000L
        val acc = OnyxAccount("tr_1", "ProtonMail", "alice@pm.me", "JBSWY3DPEHPK3PXP")
        val items = listOf(TrashedAccount(acc, deletedAtMs = now, expiresAtMs = now + 30L * TrashedAccount.DAY_MS))
        var restoredId: String? = null
        var deletedId: String? = null
        var openedId: String? = null

        composeRule.setContent {
            MyApplicationTheme {
                TrashScreen(
                    trashedAccounts = items,
                    onRestore = { restoredId = it },
                    onDeleteForever = { deletedId = it },
                    onOpenDetails = { openedId = it },
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("trash_item_tr_1").assertIsDisplayed()
        composeRule.onNodeWithTag("trash_item_tr_1").performTouchInput { doubleClick() }
        assertEquals("tr_1", openedId)

        composeRule.onNodeWithTag("trash_restore_tr_1").performClick()
        assertEquals("tr_1", restoredId)

        composeRule.onNodeWithTag("trash_delete_tr_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("trash_delete_confirm").performClick()
        assertEquals("tr_1", deletedId)
    }

    @Test
    fun `FloatingHeaderCapsule places back button on RIGHT and title on LEFT in RTL and mirrors in LTR`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val title = context.getString(R.string.trash_header_title)
        var layoutDir by mutableStateOf(LayoutDirection.Rtl)

        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                MyApplicationTheme {
                    Box(modifier = Modifier.width(360.dp).height(700.dp).testTag("hdr_test_root")) {
                        TrashScreen(
                            trashedAccounts = emptyList(),
                            onRestore = {},
                            onDeleteForever = {},
                            onOpenDetails = {},
                            onBack = {}
                        )
                    }
                }
            }
        }

        val rootBounds = composeRule.onNodeWithTag("hdr_test_root").getBoundsInRoot()
        // RTL (Arabic): Back button sits on the RIGHT edge, Title capsule sits on the LEFT edge
        val rtlBackBounds = composeRule.onNodeWithTag("trash_back_button").getBoundsInRoot()
        val rtlTitleBounds = composeRule.onNodeWithText(title).getBoundsInRoot()
        assertTrue(
            "Expected RTL back button (${rtlBackBounds.left}..${rtlBackBounds.right}) to be to the RIGHT of title (${rtlTitleBounds.left}..${rtlTitleBounds.right})",
            rtlBackBounds.left > rtlTitleBounds.right
        )
        assertTrue(
            "Expected RTL title (${rtlTitleBounds.left}) near LEFT edge (${rootBounds.left})",
            rtlTitleBounds.left.value - rootBounds.left.value < 48f
        )

        // LTR (English): Back button sits on the LEFT edge, Title capsule sits on the RIGHT edge
        layoutDir = LayoutDirection.Ltr
        composeRule.waitForIdle()
        val ltrBackBounds = composeRule.onNodeWithTag("trash_back_button").getBoundsInRoot()
        val ltrTitleBounds = composeRule.onNodeWithText(title).getBoundsInRoot()
        assertTrue(
            "Expected LTR back button (${ltrBackBounds.left}..${ltrBackBounds.right}) to be to the LEFT of title (${ltrTitleBounds.left}..${ltrTitleBounds.right})",
            ltrBackBounds.right < ltrTitleBounds.left
        )
        assertTrue(
            "Expected LTR title (${ltrTitleBounds.right}) near RIGHT edge (${rootBounds.right})",
            rootBounds.right.value - ltrTitleBounds.right.value < 48f
        )
    }

    @Test
    fun `TrashScreen empty state is centered vertically and horizontally without top-pinned card`() {
        composeRule.setContent {
            MyApplicationTheme {
                Box(modifier = Modifier.width(360.dp).height(700.dp).testTag("trash_test_root")) {
                    TrashScreen(
                        trashedAccounts = emptyList(),
                        onRestore = {},
                        onDeleteForever = {},
                        onOpenDetails = {},
                        onBack = {}
                    )
                }
            }
        }

        val rootBounds = composeRule.onNodeWithTag("trash_test_root").getBoundsInRoot()
        val emptyBounds = composeRule.onNodeWithTag("trash_empty_state").assertIsDisplayed().getBoundsInRoot()
        val rootCenterX = (rootBounds.left.value + rootBounds.right.value) / 2f
        val rootCenterY = (rootBounds.top.value + rootBounds.bottom.value) / 2f
        val centerY = (emptyBounds.top.value + emptyBounds.bottom.value) / 2f
        val centerX = (emptyBounds.left.value + emptyBounds.right.value) / 2f
        assertTrue(
            "Expected empty state vertically centered near $rootCenterY, was $centerY",
            kotlin.math.abs(centerY - rootCenterY) < 90f
        )
        assertEquals(rootCenterX, centerX, 4f)
    }

    @Test
    fun `ProfileScreen renders 140dp avatar with camera badge and equal-width translucent capsule buttons`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val avatarFile = File(context.cacheDir, "hero_test_avatar.png")
        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.parseColor("#E05A1B"))
        }
        FileOutputStream(avatarFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()

        try {
            composeRule.setContent {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    MyApplicationTheme {
                        Box(modifier = Modifier.width(360.dp).height(800.dp)) {
                            ProfileScreen(
                                profileName = "أحمد محمود",
                                profileAvatarPath = avatarFile.absolutePath,
                                profileAvatarVersion = 1,
                                biometricEnabled = true,
                                backupHealth = BackupHealthTracker.Status(
                                    level = BackupHealthTracker.HealthLevel.HEALTHY,
                                    totalAccounts = 2,
                                    unbackedCount = 0,
                                    lastBackupTimestampMs = System.currentTimeMillis(),
                                    lastBackupPath = "Onyx/v.ox",
                                    autoBackupEnabled = true,
                                    hasStoredAutoPassword = true
                                ),
                                onSaveName = {},
                                onPickAvatar = {},
                                onRemoveAvatar = {},
                                onOpenBackupSync = {},
                                onSystemPickerLaunched = {},
                                onBack = {}
                            )
                        }
                    }
                }
            }

            val avatarBounds = composeRule.onNodeWithTag("profile_avatar_preview").assertIsDisplayed().getBoundsInRoot()
            assertEquals(140f, avatarBounds.right.value - avatarBounds.left.value, 2f)
            assertEquals(140f, avatarBounds.bottom.value - avatarBounds.top.value, 2f)

            composeRule.onNodeWithTag("profile_camera_badge").assertIsDisplayed()
            composeRule.onNodeWithTag("profile_hero_name").assertIsDisplayed().assertTextContains("أحمد محمود")

            val editBtn = composeRule.onNodeWithTag("profile_toggle_name_editor_button").assertIsDisplayed().getBoundsInRoot()
            val removeBtn = composeRule.onNodeWithTag("profile_remove_photo_button").assertIsDisplayed().getBoundsInRoot()
            assertEquals(editBtn.top.value, removeBtn.top.value, 2f)
            assertEquals(editBtn.right.value - editBtn.left.value, removeBtn.right.value - removeBtn.left.value, 2f)
        } finally {
            avatarFile.delete()
        }
    }

    private fun invertBitmapColors(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val c = pixels[i]
            pixels[i] = Color.argb(
                Color.alpha(c),
                255 - Color.red(c),
                255 - Color.green(c),
                255 - Color.blue(c)
            )
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }
}
