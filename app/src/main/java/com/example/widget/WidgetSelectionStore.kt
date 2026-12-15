package com.example.widget

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray

/**
 * Persists strictly the ordered list of widget account IDs (up to [MAX_WIDGET_ACCOUNTS] = 3),
 * the active widget slot index (`0..2`), and one-shot tile prompt metadata.
 *
 * Security invariant: stores ZERO OTP secrets, ZERO cryptographic parameters, and ZERO OTP codes.
 */
class WidgetSelectionStore(
    context: Context,
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
) {

    sealed class ToggleResult {
        data class Updated(val selectedIds: List<String>, val added: Boolean) : ToggleResult()
        data class CapacityReached(val currentIds: List<String>) : ToggleResult()
    }

    fun getSelectedAccountIds(): List<String> {
        val raw = prefs.getString(KEY_SELECTED_IDS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val result = ArrayList<String>(MAX_WIDGET_ACCOUNTS)
            for (i in 0 until arr.length()) {
                val id = arr.optString(i).trim()
                if (id.isNotEmpty() && id !in result && result.size < MAX_WIDGET_ACCOUNTS) {
                    result.add(id)
                }
            }
            result
        }.getOrDefault(emptyList())
    }

    fun isSelected(accountId: String): Boolean = accountId in getSelectedAccountIds()

    fun getActiveSlotIndex(itemCount: Int = getSelectedAccountIds().size): Int {
        if (itemCount <= 0) return 0
        val stored = prefs.getInt(KEY_ACTIVE_SLOT, 0)
        return stored.coerceIn(0, itemCount - 1)
    }

    fun setActiveSlotIndex(index: Int, itemCount: Int = getSelectedAccountIds().size) {
        val clamped = if (itemCount <= 0) 0 else index.coerceIn(0, itemCount - 1)
        prefs.edit().putInt(KEY_ACTIVE_SLOT, clamped).apply()
    }

    fun setAccountEnabled(accountId: String, enabled: Boolean): ToggleResult {
        val trimmed = accountId.trim()
        if (trimmed.isEmpty()) return ToggleResult.Updated(getSelectedAccountIds(), added = false)
        val current = getSelectedAccountIds()
        if (enabled) {
            if (trimmed in current) {
                return ToggleResult.Updated(current, added = false)
            }
            if (current.size >= MAX_WIDGET_ACCOUNTS) {
                return ToggleResult.CapacityReached(current)
            }
            val updated = current + trimmed
            saveSelectedIds(updated, preferredActiveId = null, previousIds = current)
            return ToggleResult.Updated(updated, added = true)
        } else {
            if (trimmed !in current) {
                return ToggleResult.Updated(current, added = false)
            }
            val oldActiveId = current.getOrNull(getActiveSlotIndex(current.size))
            val updated = current.filterNot { it == trimmed }
            saveSelectedIds(updated, preferredActiveId = oldActiveId, previousIds = current)
            return ToggleResult.Updated(updated, added = false)
        }
    }

    fun pruneToValidIds(validIds: Set<String>): List<String> {
        val current = getSelectedAccountIds()
        val oldActiveId = current.getOrNull(getActiveSlotIndex(current.size))
        val filtered = current.filter { it in validIds }
        if (filtered != current) {
            saveSelectedIds(filtered, preferredActiveId = oldActiveId, previousIds = current)
        }
        return filtered
    }

    fun clearAll() {
        prefs.edit()
            .remove(KEY_SELECTED_IDS)
            .putInt(KEY_ACTIVE_SLOT, 0)
            .apply()
    }

    fun hasShownTilePrompt(): Boolean = prefs.getBoolean(KEY_TILE_PROMPT_SHOWN, false)

    fun markTilePromptShown() {
        prefs.edit().putBoolean(KEY_TILE_PROMPT_SHOWN, true).apply()
    }

    private fun saveSelectedIds(
        ids: List<String>,
        preferredActiveId: String?,
        previousIds: List<String>
    ) {
        val capped = ids.distinct().take(MAX_WIDGET_ACCOUNTS)
        val arr = JSONArray().apply { capped.forEach { put(it) } }
        val nextActiveIndex = when {
            capped.isEmpty() -> 0
            preferredActiveId != null && preferredActiveId in capped -> capped.indexOf(preferredActiveId)
            else -> prefs.getInt(KEY_ACTIVE_SLOT, 0).coerceIn(0, (capped.size - 1).coerceAtLeast(0))
        }
        if (capped != previousIds) {
            prefs.edit()
                .putString(KEY_SELECTED_IDS, arr.toString())
                .putInt(KEY_ACTIVE_SLOT, nextActiveIndex)
                .apply()
        } else {
            prefs.edit().putInt(KEY_ACTIVE_SLOT, nextActiveIndex).apply()
        }
    }

    companion object {
        const val PREFS_NAME = "onyx_widget_prefs"
        const val MAX_WIDGET_ACCOUNTS = 3
        private const val KEY_SELECTED_IDS = "selected_account_ids"
        private const val KEY_ACTIVE_SLOT = "active_slot_index"
        private const val KEY_TILE_PROMPT_SHOWN = "tile_prompt_shown"
    }
}
