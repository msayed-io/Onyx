package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.FolderValidationResult
import com.example.data.OnyxFolder
import com.example.data.PinFoldersMerger
import com.example.data.PinFoldersState
import com.example.data.PinFoldersStore
import com.example.data.TogglePinResult
import com.example.model.OnyxAccount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PinFoldersStoreAndMergerTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.getSharedPreferences(PinFoldersStore.SECURE_PREFS, Context.MODE_PRIVATE).edit().clear().commit()
        app.getSharedPreferences(PinFoldersStore.FALLBACK_PREFS, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun makeAccounts(count: Int): List<OnyxAccount> = (1..count).map { idx ->
        OnyxAccount(
            id = "acc_$idx",
            issuer = "Issuer $idx",
            accountName = "user$idx@example.com",
            secret = "JBSWY3DPEHPK3PXP"
        )
    }

    @Test
    fun `fresh store starts completely empty with zero folders and zero pinned`() {
        val prefs = app.getSharedPreferences("pf_test_clean", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val store = PinFoldersStore(app, prefsOverride = prefs)
        val loaded = store.load()
        assertTrue(loaded.folders.isEmpty())
        assertTrue(loaded.accountFolderMap.isEmpty())
        assertTrue(loaded.pinnedIds.isEmpty())
        assertTrue(loaded.customOrderIds.isEmpty())
    }

    @Test
    fun `store round trips folders mappings pins and order and holds zero secrets`() {
        val prefs = app.getSharedPreferences("pf_test_roundtrip", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val store = PinFoldersStore(app, prefsOverride = prefs)

        val state = PinFoldersState(
            folders = listOf(OnyxFolder("f1", "العمل"), OnyxFolder("f2", "البنوك")),
            accountFolderMap = mapOf("acc_1" to "f1", "acc_2" to "f2", "acc_bad" to "missing"),
            pinnedIds = listOf("acc_2", "acc_1"),
            customOrderIds = listOf("acc_3", "acc_1", "acc_2")
        )
        store.save(state)
        val reloaded = store.load()

        assertEquals(listOf(OnyxFolder("f1", "العمل"), OnyxFolder("f2", "البنوك")), reloaded.folders)
        assertEquals(mapOf("acc_1" to "f1", "acc_2" to "f2"), reloaded.accountFolderMap)
        assertEquals(listOf("acc_2", "acc_1"), reloaded.pinnedIds)
        assertEquals(listOf("acc_3", "acc_1", "acc_2"), reloaded.customOrderIds)

        val allValues = prefs.all.values.joinToString(" ")
        assertFalse(allValues.contains("JBSWY3DPEHPK3PXP"))
        assertFalse(allValues.contains("secret"))
    }

    @Test
    fun `pin limit is strictly 3 globally across all folders and unpin frees slot`() {
        val accounts = makeAccounts(6)
        val activeIds = accounts.map { it.id }.toSet()
        var state = PinFoldersState(
            folders = listOf(OnyxFolder("f1", "العمل"), OnyxFolder("f2", "البنوك")),
            accountFolderMap = mapOf("acc_1" to "f1", "acc_2" to "f1", "acc_3" to "f2", "acc_4" to "f2")
        )

        listOf("acc_1", "acc_2", "acc_3").forEach { id ->
            val res = PinFoldersMerger.togglePin(state, id, activeIds)
            assertTrue(res is TogglePinResult.Pinned)
            state = (res as TogglePinResult.Pinned).state
        }
        assertEquals(3, state.pinnedIds.size)

        val fourth = PinFoldersMerger.togglePin(state, "acc_4", activeIds)
        assertTrue(fourth is TogglePinResult.LimitReached)

        val unpinned = PinFoldersMerger.togglePin(state, "acc_2", activeIds)
        assertTrue(unpinned is TogglePinResult.Unpinned)
        state = (unpinned as TogglePinResult.Unpinned).state
        assertEquals(2, state.pinnedIds.size)

        val retryFourth = PinFoldersMerger.togglePin(state, "acc_4", activeIds)
        assertTrue(retryFourth is TogglePinResult.Pinned)
    }

    @Test
    fun `folder validation trims enforces 24 chars and rejects case insensitive duplicates`() {
        val existing = listOf(OnyxFolder("f1", "Work"), OnyxFolder("f2", "البنوك"))
        assertTrue(PinFoldersMerger.validateFolderName("   ", existing) is FolderValidationResult.Empty)
        assertTrue(PinFoldersMerger.validateFolderName("work", existing) is FolderValidationResult.Duplicate)
        assertTrue(PinFoldersMerger.validateFolderName("  WORK ", existing) is FolderValidationResult.Duplicate)
        assertTrue(PinFoldersMerger.validateFolderName(" البنوك ", existing) is FolderValidationResult.Duplicate)
        assertTrue(PinFoldersMerger.validateFolderName("a".repeat(25), existing) is FolderValidationResult.TooLong)

        val ok = PinFoldersMerger.validateFolderName("  Personal  ", existing)
        assertEquals(FolderValidationResult.Valid("Personal"), ok)

        val ok24 = PinFoldersMerger.validateFolderName("a".repeat(24), existing)
        assertTrue(ok24 is FolderValidationResult.Valid)
    }

    @Test
    fun `section headers appear only when both pinned and regular items exist in current view`() {
        val accounts = makeAccounts(4)
        val state = PinFoldersState(
            folders = listOf(OnyxFolder("f1", "A"), OnyxFolder("f2", "B")),
            accountFolderMap = mapOf("acc_1" to "f1", "acc_2" to "f1", "acc_3" to "f2"),
            pinnedIds = listOf("acc_1", "acc_2")
        )

        val allView = PinFoldersMerger.buildVisibleSections(accounts, state, activeFolderId = null, query = "")
        assertTrue(allView.showSectionHeaders)
        assertEquals(listOf("acc_1", "acc_2"), allView.pinned.map { it.id })
        assertEquals(listOf("acc_3", "acc_4"), allView.regular.map { it.id })

        val folder1OnlyPinned = PinFoldersMerger.buildVisibleSections(accounts, state, activeFolderId = "f1", query = "")
        assertFalse(folder1OnlyPinned.showSectionHeaders)
        assertEquals(2, folder1OnlyPinned.pinned.size)
        assertEquals(0, folder1OnlyPinned.regular.size)

        val folder2OnlyRegular = PinFoldersMerger.buildVisibleSections(accounts, state, activeFolderId = "f2", query = "")
        assertFalse(folder2OnlyRegular.showSectionHeaders)
        assertEquals(0, folder2OnlyRegular.pinned.size)
        assertEquals(1, folder2OnlyRegular.regular.size)
    }

    @Test
    fun `filtered pos reorder updates only visible positions across 45 accounts`() {
        val accounts = makeAccounts(45)
        // Put acc_5, acc_15, acc_30 in folder f1; acc_15 is pinned, acc_5 & acc_30 are regular.
        val map = mapOf("acc_5" to "f1", "acc_15" to "f1", "acc_30" to "f1")
        val initialOrder = accounts.map { it.id }
        val state = PinFoldersState(
            folders = listOf(OnyxFolder("f1", "العمل")),
            accountFolderMap = map,
            pinnedIds = listOf("acc_15"),
            customOrderIds = initialOrder
        )

        // User swaps regular items inside f1: acc_30 before acc_5
        val after = PinFoldersMerger.applyViewReorder(
            accounts = accounts,
            state = state,
            reorderedPinnedIds = listOf("acc_15"),
            reorderedRegularIds = listOf("acc_30", "acc_5")
        )

        // Global indices of acc_5 (4) and acc_30 (29) swapped while ALL 43 other items kept exact indices!
        assertEquals("acc_30", after.customOrderIds[4])
        assertEquals("acc_5", after.customOrderIds[29])
        assertEquals("acc_15", after.customOrderIds[14])
        assertEquals("acc_1", after.customOrderIds[0])
        assertEquals("acc_45", after.customOrderIds[44])
    }

    @Test
    fun `mergeAccountsOrder preserves newly added items first while retaining saved order`() {
        val savedOrder = listOf("acc_3", "acc_1", "acc_2")
        val accounts = listOf(
            OnyxAccount(id = "acc_new", issuer = "New", accountName = "n@x.com", secret = "JBSWY3DPEHPK3PXP"),
            OnyxAccount(id = "acc_1", issuer = "1", accountName = "1@x.com", secret = "JBSWY3DPEHPK3PXP"),
            OnyxAccount(id = "acc_2", issuer = "2", accountName = "2@x.com", secret = "JBSWY3DPEHPK3PXP"),
            OnyxAccount(id = "acc_3", issuer = "3", accountName = "3@x.com", secret = "JBSWY3DPEHPK3PXP")
        )
        val merged = PinFoldersMerger.mergeAccountsOrder(accounts, savedOrder)
        assertEquals(listOf("acc_new", "acc_3", "acc_1", "acc_2"), merged.map { it.id })
    }

    @Test
    fun `trash move unpins without losing folder and permanent delete strips all metadata`() {
        var state = PinFoldersState(
            folders = listOf(OnyxFolder("f1", "العمل")),
            accountFolderMap = mapOf("acc_1" to "f1"),
            pinnedIds = listOf("acc_1"),
            customOrderIds = listOf("acc_1", "acc_2")
        )

        state = PinFoldersMerger.onAccountMovedToTrash(state, "acc_1")
        assertTrue(state.pinnedIds.isEmpty())
        assertEquals("f1", state.accountFolderMap["acc_1"])

        state = PinFoldersMerger.removeAccountPermanently(state, "acc_1")
        assertNull(state.accountFolderMap["acc_1"])
        assertEquals(listOf("acc_2"), state.customOrderIds)
    }
}
