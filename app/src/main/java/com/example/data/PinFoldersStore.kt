package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local encrypted persistence for user-defined folders, account-folder associations,
 * pinned account IDs (up to 3), and custom manual order IDs.
 *
 * Security invariant: stores ZERO OTP secrets, cryptographic keys, counters, or codes.
 * Starts completely empty (0 folders, 0 pinned accounts, empty custom order).
 */
class PinFoldersStore(
    context: Context,
    prefsOverride: SharedPreferences? = null
) {
    private val appContext = context.applicationContext

    private val prefs: SharedPreferences by lazy {
        prefsOverride ?: openEncrypted()
    }

    private fun openEncrypted(): SharedPreferences {
        return runCatching {
            val masterKey = MasterKey.Builder(appContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                appContext,
                SECURE_PREFS,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }.getOrElse { error ->
            Log.w(TAG, "Falling back to private SharedPreferences for PinFolders metadata", error)
            appContext.getSharedPreferences(FALLBACK_PREFS, Context.MODE_PRIVATE)
        }
    }

    fun load(): PinFoldersState {
        val raw = prefs.getString(KEY_STATE_JSON, null) ?: return PinFoldersState()
        return runCatching {
            val root = JSONObject(raw)

            val foldersJson = root.optJSONArray("folders") ?: JSONArray()
            val folders = buildList {
                val seenIds = HashSet<String>()
                for (i in 0 until foldersJson.length()) {
                    val obj = foldersJson.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val name = obj.optString("name").trim()
                    if (id.isNotEmpty() && name.isNotEmpty() && seenIds.add(id)) {
                        add(OnyxFolder(id = id, name = name))
                    }
                }
            }

            val folderIdSet = folders.map { it.id }.toSet()
            val mapJson = root.optJSONObject("accountFolderMap") ?: JSONObject()
            val accountFolderMap = LinkedHashMap<String, String>()
            val keys = mapJson.keys()
            while (keys.hasNext()) {
                val accountId = keys.next().trim()
                val folderId = mapJson.optString(accountId).trim()
                if (accountId.isNotEmpty() && folderId in folderIdSet) {
                    accountFolderMap[accountId] = folderId
                }
            }

            val pinnedJson = root.optJSONArray("pinnedIds") ?: JSONArray()
            val pinnedIds = buildList {
                val seen = HashSet<String>()
                for (i in 0 until pinnedJson.length()) {
                    val id = pinnedJson.optString(i).trim()
                    if (id.isNotEmpty() && seen.add(id) && size < PinFoldersMerger.MAX_PINNED) {
                        add(id)
                    }
                }
            }

            val orderJson = root.optJSONArray("customOrderIds") ?: JSONArray()
            val customOrderIds = buildList {
                val seen = HashSet<String>()
                for (i in 0 until orderJson.length()) {
                    val id = orderJson.optString(i).trim()
                    if (id.isNotEmpty() && seen.add(id)) {
                        add(id)
                    }
                }
            }

            PinFoldersState(
                folders = folders,
                accountFolderMap = accountFolderMap,
                pinnedIds = pinnedIds,
                customOrderIds = customOrderIds
            )
        }.getOrDefault(PinFoldersState())
    }

    fun save(state: PinFoldersState) {
        val folderIds = state.folders.map { it.id }.toSet()
        val root = JSONObject().apply {
            put("folders", JSONArray().apply {
                state.folders.distinctBy { it.id }.forEach { folder ->
                    val name = folder.name.trim()
                    if (folder.id.isNotBlank() && name.isNotEmpty()) {
                        put(JSONObject().apply {
                            put("id", folder.id)
                            put("name", name)
                        })
                    }
                }
            })
            put("accountFolderMap", JSONObject().apply {
                state.accountFolderMap.forEach { (accountId, folderId) ->
                    if (accountId.isNotBlank() && folderId in folderIds) {
                        put(accountId, folderId)
                    }
                }
            })
            put("pinnedIds", JSONArray().apply {
                state.pinnedIds
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .take(PinFoldersMerger.MAX_PINNED)
                    .forEach { put(it) }
            })
            put("customOrderIds", JSONArray().apply {
                state.customOrderIds
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .forEach { put(it) }
            })
        }
        prefs.edit().putString(KEY_STATE_JSON, root.toString()).commit()
    }

    fun wipeAll() {
        prefs.edit().remove(KEY_STATE_JSON).clear().commit()
    }

    companion object {
        private const val TAG = "PinFoldersStore"
        const val SECURE_PREFS = "onyx_pin_folders_secure"
        const val FALLBACK_PREFS = "onyx_pin_folders_fallback"
        private const val KEY_STATE_JSON = "pin_folders_state_json"
    }
}
