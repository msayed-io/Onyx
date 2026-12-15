package com.example.widget

import android.content.Context
import androidx.annotation.VisibleForTesting
import com.example.data.AccountsStore
import com.example.model.OnyxAccount

/**
 * Resolves the ordered widget [WidgetAccountSummary] list and active slot index
 * from [WidgetSelectionStore] + encrypted active accounts in [AccountsStore].
 *
 * Strictly drops secret keys, algorithms, periods, counters, and codes during projection.
 */
object WidgetAccountsResolver {

    @Volatile
    private var inProcessAccounts: List<OnyxAccount>? = null

    @VisibleForTesting
    internal var testAccountsProvider: ((Context) -> List<OnyxAccount>)? = null

    fun updateInProcessAccounts(accounts: List<OnyxAccount>) {
        inProcessAccounts = accounts
    }

    internal fun clearInProcessAccountsForTesting() {
        inProcessAccounts = null
        testAccountsProvider = null
    }

    fun resolveSelectedSummaries(context: Context): WidgetResolvedState {
        val store = WidgetSelectionStore(context)
        val selectedIds = store.getSelectedAccountIds()
        if (selectedIds.isEmpty()) {
            return WidgetResolvedState(emptyList(), 0)
        }

        val activeAccounts = loadAuthoritativeActiveAccounts(context)
        if (activeAccounts == null) {
            return WidgetResolvedState(emptyList(), 0)
        }

        val byId = activeAccounts.associateBy { it.id }
        val resolvedIds = selectedIds.filter { it in byId }
        if (resolvedIds.size != selectedIds.size) {
            store.pruneToValidIds(byId.keys)
        }
        val summaries = resolvedIds.mapNotNull { id ->
            byId[id]?.let { WidgetAccountSummaryMapper.fromAccount(it) }
        }
        val activeIndex = store.getActiveSlotIndex(summaries.size)
        return WidgetResolvedState(accounts = summaries, activeSlotIndex = activeIndex)
    }

    /**
     * Loads the decrypted [OnyxAccount] strictly inside the app process (e.g. inside
     * [WidgetRevealActivity] ONLY after biometric verification succeeded).
     */
    fun loadVerifiedAccountById(context: Context, accountId: String): OnyxAccount? {
        val active = loadAuthoritativeActiveAccounts(context) ?: return null
        return active.firstOrNull { it.id == accountId }
    }

    fun loadVerifiedWidgetAccounts(context: Context): Pair<List<OnyxAccount>, Int> {
        val store = WidgetSelectionStore(context)
        val selectedIds = store.getSelectedAccountIds()
        if (selectedIds.isEmpty()) return emptyList<OnyxAccount>() to 0
        val active = loadAuthoritativeActiveAccounts(context) ?: return emptyList<OnyxAccount>() to 0
        val byId = active.associateBy { it.id }
        val ordered = selectedIds.mapNotNull { byId[it] }
        val activeIndex = store.getActiveSlotIndex(ordered.size)
        return ordered to activeIndex
    }

    private fun loadAuthoritativeActiveAccounts(context: Context): List<OnyxAccount>? {
        testAccountsProvider?.let { return it(context) }
        val diskResult = runCatching { AccountsStore(context).load() }
        if (diskResult.isSuccess) {
            val loaded = diskResult.getOrDefault(emptyList())
            if (loaded.isNotEmpty()) return loaded
            // When in-process VM holds newly mutated accounts or store is legitimately empty
            return inProcessAccounts ?: loaded
        }
        return inProcessAccounts
    }
}
