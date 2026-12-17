package com.example.data

import com.example.model.OnyxAccount
import java.util.UUID

data class OnyxFolder(
    val id: String,
    val name: String
)

data class PinFoldersState(
    val folders: List<OnyxFolder> = emptyList(),
    val accountFolderMap: Map<String, String> = emptyMap(),
    val pinnedIds: List<String> = emptyList(),
    val customOrderIds: List<String> = emptyList()
)

data class MainViewAccounts(
    val pinned: List<OnyxAccount>,
    val regular: List<OnyxAccount>,
    val showSectionHeaders: Boolean,
    val totalVisibleCount: Int
)

sealed class FolderValidationResult {
    data class Valid(val normalizedName: String) : FolderValidationResult()
    object Empty : FolderValidationResult()
    object TooLong : FolderValidationResult()
    object Duplicate : FolderValidationResult()
}

sealed class TogglePinResult {
    data class Pinned(val state: PinFoldersState) : TogglePinResult()
    data class Unpinned(val state: PinFoldersState) : TogglePinResult()
    object LimitReached : TogglePinResult()
}

object PinFoldersMerger {
    const val MAX_PINNED = 3
    const val MAX_FOLDER_NAME_LENGTH = 24

    /**
     * Merges stored custom ordering with incoming accounts from [AccountsStore].
     * - Existing IDs in [customOrderIds] keep their exact saved relative order.
     * - Newly added/imported IDs not yet recorded in [customOrderIds] keep their
     *   incoming order ahead of previously ordered items so newly added codes appear first.
     */
    fun mergeAccountsOrder(
        accounts: List<OnyxAccount>,
        customOrderIds: List<String>
    ): List<OnyxAccount> {
        if (accounts.isEmpty() || customOrderIds.isEmpty()) return accounts
        val byId = accounts.associateBy { it.id }
        val knownSet = customOrderIds.toHashSet()
        val unrecorded = accounts.filter { it.id !in knownSet }
        val orderedKnown = customOrderIds.mapNotNull { byId[it] }
        return unrecorded + orderedKnown
    }

    /**
     * Filters merged accounts by active folder and search query, then splits into
     * pinned and regular groups.
     * Section headers appear ONLY when both pinned and regular accounts exist in the current view.
     */
    fun buildVisibleSections(
        accounts: List<OnyxAccount>,
        state: PinFoldersState,
        activeFolderId: String?,
        query: String
    ): MainViewAccounts {
        val merged = mergeAccountsOrder(accounts, state.customOrderIds)
        val trimmedQuery = query.trim()
        val filtered = merged.filter { account ->
            val matchesFolder = activeFolderId == null || state.accountFolderMap[account.id] == activeFolderId
            val matchesQuery = trimmedQuery.isEmpty() ||
                account.displayName.contains(trimmedQuery, ignoreCase = true) ||
                account.issuer.contains(trimmedQuery, ignoreCase = true) ||
                account.accountName.contains(trimmedQuery, ignoreCase = true)
            matchesFolder && matchesQuery
        }
        val pinnedSet = state.pinnedIds.toHashSet()
        val pinned = filtered.filter { it.id in pinnedSet }
        val regular = filtered.filterNot { it.id in pinnedSet }
        return MainViewAccounts(
            pinned = pinned,
            regular = regular,
            showSectionHeaders = pinned.isNotEmpty() && regular.isNotEmpty(),
            totalVisibleCount = filtered.size
        )
    }

    /**
     * Commits a drag reorder from a filtered or unfiltered view back into the global order
     * by replacing ONLY the global slots previously occupied by each visible group
     * ([reorderedPinnedIds] within visible pinned slots, [reorderedRegularIds] within
     * visible regular slots), preserving relative positions of hidden/unfiltered accounts.
     */
    fun applyViewReorder(
        accounts: List<OnyxAccount>,
        state: PinFoldersState,
        reorderedPinnedIds: List<String>,
        reorderedRegularIds: List<String>
    ): PinFoldersState {
        if (reorderedPinnedIds.isEmpty() && reorderedRegularIds.isEmpty()) return state
        val globalIds = mergeAccountsOrder(accounts, state.customOrderIds)
            .map { it.id }
            .toMutableList()

        fun replaceGroup(reorderedGroupIds: List<String>) {
            if (reorderedGroupIds.size <= 1) return
            val groupSet = reorderedGroupIds.toHashSet()
            val targetPositions = globalIds.indices.filter { globalIds[it] in groupSet }
            if (targetPositions.size != reorderedGroupIds.size) return
            targetPositions.forEachIndexed { idx, slot ->
                globalIds[slot] = reorderedGroupIds[idx]
            }
        }

        replaceGroup(reorderedPinnedIds)
        replaceGroup(reorderedRegularIds)
        return state.copy(customOrderIds = globalIds)
    }

    fun validateFolderName(
        rawName: String,
        existingFolders: List<OnyxFolder>
    ): FolderValidationResult {
        val normalized = rawName.trim()
        if (normalized.isEmpty()) return FolderValidationResult.Empty
        if (normalized.length > MAX_FOLDER_NAME_LENGTH) return FolderValidationResult.TooLong
        val isDuplicate = existingFolders.any { it.name.trim().equals(normalized, ignoreCase = true) }
        if (isDuplicate) return FolderValidationResult.Duplicate
        return FolderValidationResult.Valid(normalized)
    }

    fun createFolder(
        state: PinFoldersState,
        normalizedName: String,
        folderId: String = "fld_${UUID.randomUUID()}"
    ): Pair<PinFoldersState, OnyxFolder> {
        val folder = OnyxFolder(id = folderId, name = normalizedName.trim())
        val updated = state.copy(folders = state.folders + folder)
        return updated to folder
    }

    fun togglePin(
        state: PinFoldersState,
        accountId: String,
        activeAccountIds: Set<String>
    ): TogglePinResult {
        val activePinned = state.pinnedIds.filter { it in activeAccountIds }
        return if (accountId in activePinned) {
            TogglePinResult.Unpinned(
                state.copy(pinnedIds = state.pinnedIds.filterNot { it == accountId })
            )
        } else if (activePinned.size >= MAX_PINNED) {
            TogglePinResult.LimitReached
        } else {
            val cleanedPinned = activePinned + accountId
            TogglePinResult.Pinned(state.copy(pinnedIds = cleanedPinned))
        }
    }

    fun moveToFolder(
        state: PinFoldersState,
        accountId: String,
        folderId: String?
    ): PinFoldersState {
        val updatedMap = LinkedHashMap(state.accountFolderMap)
        if (folderId == null) {
            updatedMap.remove(accountId)
        } else if (state.folders.any { it.id == folderId }) {
            updatedMap[accountId] = folderId
        }
        return state.copy(accountFolderMap = updatedMap)
    }

    /**
     * When permanently purging an account (deleted forever or expired from Trash),
     * remove all remaining metadata references to [accountId].
     */
    fun removeAccountPermanently(
        state: PinFoldersState,
        accountId: String
    ): PinFoldersState {
        return state.copy(
            accountFolderMap = state.accountFolderMap - accountId,
            pinnedIds = state.pinnedIds.filterNot { it == accountId },
            customOrderIds = state.customOrderIds.filterNot { it == accountId }
        )
    }

    /**
     * When moving an account to 30-day Trash (reversible), unpin it so it never
     * occupies one of the 3 active pin slots, while preserving folder assignment.
     */
    fun onAccountMovedToTrash(
        state: PinFoldersState,
        accountId: String
    ): PinFoldersState {
        return if (accountId in state.pinnedIds) {
            state.copy(pinnedIds = state.pinnedIds.filterNot { it == accountId })
        } else {
            state
        }
    }
}
