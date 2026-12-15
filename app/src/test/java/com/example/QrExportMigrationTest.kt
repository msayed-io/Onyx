package com.example

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.crypto.MigrationPayloadDecoder
import com.example.crypto.MigrationPayloadEncoder
import com.example.crypto.QrCodeGenerator
import com.example.model.OnyxAccount
import com.example.ui.screens.PostExportActionDialog
import com.example.ui.screens.QrExportBottomSheet
import com.example.ui.screens.RadicalDeleteConfirmDialog
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.OnyxViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QrExportMigrationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `encodes single batch and round trips through MigrationPayloadDecoder`() {
        val accounts = listOf(
            OnyxAccount("1", "Google", "alice@gmail.com", "JBSWY3DPEHPK3PXP", "SHA-1", 6, 30),
            OnyxAccount("2", "GitHub", "dev@example.com", "GEZDGNBVGY3TQOJQ", "SHA-256", 8, 30),
            OnyxAccount("3", "Proton", "sec@proton.me", "MFRGGZDFMZTWQ2LK", "SHA-512", 6, 30)
        )

        val result = MigrationPayloadEncoder.encode(accounts, batchId = 123456)
        assertEquals(0, result.skippedCount)
        assertEquals(1, result.batches.size)

        val batch = result.batches.single()
        assertEquals(0, batch.batchIndex)
        assertEquals(1, batch.batchSize)
        assertTrue(batch.uri.startsWith("otpauth-migration://offline?data="))

        val decoded = MigrationPayloadDecoder.decode(batch.uri)
        assertEquals(1, decoded.batchSize)
        assertEquals(0, decoded.batchIndex)
        assertEquals(123456, decoded.batchId)
        assertEquals(3, decoded.accounts.size)

        assertEquals("Google", decoded.accounts[0].issuer)
        assertEquals("alice@gmail.com", decoded.accounts[0].accountName)
        assertEquals("JBSWY3DPEHPK3PXP", decoded.accounts[0].secret)
        assertEquals("SHA-1", decoded.accounts[0].algorithm)
        assertEquals(6, decoded.accounts[0].digits)

        assertEquals("GitHub", decoded.accounts[1].issuer)
        assertEquals("dev@example.com", decoded.accounts[1].accountName)
        assertEquals("GEZDGNBVGY3TQOJQ", decoded.accounts[1].secret)
        assertEquals("SHA-256", decoded.accounts[1].algorithm)
        assertEquals(8, decoded.accounts[1].digits)

        assertEquals("Proton", decoded.accounts[2].issuer)
        assertEquals("sec@proton.me", decoded.accounts[2].accountName)
        assertEquals("MFRGGZDFMZTWQ2LK", decoded.accounts[2].secret)
        assertEquals("SHA-512", decoded.accounts[2].algorithm)
        assertEquals(6, decoded.accounts[2].digits)
    }

    @Test
    fun `splits large account lists into batches of at most 6 accounts`() {
        val accounts = (1..14).map { idx ->
            OnyxAccount(
                id = "id_$idx",
                issuer = "Service $idx",
                accountName = "user$idx@example.com",
                secret = "JBSWY3DPEHPK3PXP"
            )
        }

        val result = MigrationPayloadEncoder.encode(accounts, batchId = 98765)
        assertEquals(0, result.skippedCount)
        assertEquals(3, result.batches.size)

        assertEquals(6, result.batches[0].accounts.size)
        assertEquals(6, result.batches[1].accounts.size)
        assertEquals(2, result.batches[2].accounts.size)

        val roundTripped = result.batches.flatMapIndexed { index, batch ->
            assertEquals(index, batch.batchIndex)
            assertEquals(3, batch.batchSize)
            val decoded = MigrationPayloadDecoder.decode(batch.uri)
            assertEquals(index, decoded.batchIndex)
            assertEquals(3, decoded.batchSize)
            assertEquals(98765, decoded.batchId)
            decoded.accounts
        }
        assertEquals(14, roundTripped.size)
        assertEquals("Service 1", roundTripped.first().issuer)
        assertEquals("Service 14", roundTripped.last().issuer)
    }

    @Test
    fun `skips invalid secrets and generates scannable QR bitmap`() {
        val accounts = listOf(
            OnyxAccount("1", "Valid", "ok@example.com", "JBSWY3DPEHPK3PXP"),
            OnyxAccount("2", "Invalid", "bad@example.com", "NOT!VALID!BASE32")
        )
        val result = MigrationPayloadEncoder.encode(accounts)
        assertEquals(1, result.skippedCount)
        assertEquals(1, result.batches.size)

        val bmp = QrCodeGenerator.generateBitmap(result.batches.single().uri, sizePx = 512)
        assertNotNull(bmp)
        assertEquals(512, bmp!!.width)
        assertEquals(512, bmp.height)
    }

    @Test
    fun `viewModel accumulates multi-QR migration batches until final QR is scanned`() {
        val secrets = listOf(
            "JBSWY3DPEHPK3PXP",
            "GEZDGNBVGY3TQOJQ",
            "MFRGGZDFMZTWQ2LK",
            "ORSXG5A=",
            "NBSWY3DP",
            "KRSXG5A=",
            "MJQXIZLTON2A====",
            "OVZWK4TFOJQW2==="
        )
        val accounts = secrets.mapIndexed { idx, secret ->
            OnyxAccount("id_$idx", "Svc$idx", "u$idx@x.com", secret)
        }
        val batches = MigrationPayloadEncoder.encode(accounts, batchId = 555777).batches
        assertEquals(2, batches.size)

        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = OnyxViewModel(app)

        val firstOutcome = vm.importMigrationUri(batches[0].uri)
        assertTrue(firstOutcome is OnyxViewModel.MigrationScanOutcome.ContinueScanning)
        val c1 = firstOutcome as OnyxViewModel.MigrationScanOutcome.ContinueScanning
        assertEquals(1, c1.scannedCount)
        assertEquals(2, c1.totalBatches)
        assertFalse(c1.alreadyScannedBatch)

        val dupOutcome = vm.importMigrationUri(batches[0].uri)
        assertTrue(dupOutcome is OnyxViewModel.MigrationScanOutcome.ContinueScanning)
        assertTrue((dupOutcome as OnyxViewModel.MigrationScanOutcome.ContinueScanning).alreadyScannedBatch)

        val secondOutcome = vm.importMigrationUri(batches[1].uri)
        assertTrue(secondOutcome is OnyxViewModel.MigrationScanOutcome.Completed)
    }

    @Test
    fun `multi-batch QR sheet shows Next then Done and triggers callback`() {
        val accounts = (1..8).map { idx ->
            OnyxAccount("id_$idx", "Svc$idx", "u$idx@x.com", "JBSWY3DPEHPK3PXP")
        }
        val batches = MigrationPayloadEncoder.encode(accounts).batches
        assertEquals(2, batches.size)

        var doneCalled = false
        composeRule.setContent {
            MyApplicationTheme {
                QrExportBottomSheet(
                    batches = batches,
                    skippedCount = 0,
                    onDismiss = {},
                    onDone = { doneCalled = true }
                )
            }
        }

        composeRule.onNodeWithText("Code 1 of 2").assertDoesNotExist()
        composeRule.onNodeWithTag("qr_export_cancel_button").assertIsDisplayed()
        composeRule.onNodeWithTag("qr_export_next_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("qr_export_prev_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("qr_export_next_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("qr_export_done_button").assertIsDisplayed().performClick()
        assertTrue(doneCalled)
    }

    @Test
    fun `post export dialogs navigate from delete request to radical wipe confirmation`() {
        var deleteRequested by mutableStateOf(false)
        var wipeConfirmed = false

        composeRule.setContent {
            MyApplicationTheme {
                if (!deleteRequested) {
                    PostExportActionDialog(
                        onKeepAccounts = {},
                        onRequestDeleteAll = { deleteRequested = true }
                    )
                } else {
                    RadicalDeleteConfirmDialog(
                        accountsCount = 4,
                        onConfirmWipe = { wipeConfirmed = true },
                        onCancel = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("qr_export_keep_button").assertIsDisplayed()
        composeRule.onNodeWithTag("qr_export_delete_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("qr_export_wipe_cancel_button").assertIsDisplayed()
        composeRule.onNodeWithTag("qr_export_wipe_confirm_button").assertIsDisplayed().performClick()
        assertTrue(wipeConfirmed)
    }

    @Test
    fun `round trips accounts with plus slash padding Arabic labels and QR bitmap decoding`() {
        val reader = com.google.zxing.qrcode.QRCodeReader()
        val accounts = listOf(
            OnyxAccount("1", "جوجل + خدمات", "user+tag/test@gmail.com", "7777777777777777", "SHA-1", 6, 30),
            OnyxAccount("2", "مايكروسوفت", "mohamed@outlook.com", "6666666666666666", "SHA-256", 8, 30),
            OnyxAccount("3", "GitHub?", "dev+1/2=3@github.com", "3777777777777776", "SHA-512", 6, 30),
            OnyxAccount("4", "Discord", "a", "ZZZZZZZZZZZZZZZZ", "SHA-1", 6, 30),
            OnyxAccount("5", "Cloudflare", "cf@example.com", "MFRGGZDFMZTWQ2LK", "SHA-1", 6, 30),
            OnyxAccount("6", "AWS", "root@aws.amazon.com", "GEZDGNBVGY3TQOJQ", "SHA-1", 6, 30),
            OnyxAccount("7", "Proton", "p@pm.me", "JBSWY3DPEHPK3PXP", "SHA-1", 6, 30)
        )

        var sawPlus = false
        var sawSlash = false
        for (trial in 1..25) {
            val result = MigrationPayloadEncoder.encode(accounts, batchId = trial * 104729 + 7)
            for (batch in result.batches) {
                if (batch.uri.contains("%2B")) sawPlus = true
                if (batch.uri.contains("%2F")) sawSlash = true

                val bmp = QrCodeGenerator.generateBitmap(batch.uri, sizePx = 720)!!
                val pixels = IntArray(bmp.width * bmp.height)
                bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
                val source = com.google.zxing.RGBLuminanceSource(bmp.width, bmp.height, pixels)
                val binary = com.google.zxing.BinaryBitmap(com.google.zxing.common.HybridBinarizer(source))
                val qrText = reader.decode(binary).text
                assertEquals(batch.uri, qrText)

                val decoded = try {
                    MigrationPayloadDecoder.decode(qrText)
                } catch (e: Exception) {
                    throw AssertionError("Failed on trial=$trial batch=${batch.batchIndex} uri=${batch.uri}: ${e.message}", e)
                }
                assertEquals(batch.accounts.size, decoded.accounts.size)
            }
        }
        assertTrue("Expected at least one trial to contain '+' (%2B)", sawPlus)
        assertTrue("Expected at least one trial to contain '/' (%2F)", sawSlash)
    }
}
