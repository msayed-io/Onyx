package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.model.OnyxAccount
import com.example.model.TrashedAccount
import org.json.JSONArray
import org.json.JSONObject

/**
 * Keystore-encrypted persistence for temporarily deleted accounts (30-day retention).
 * Automatically prunes any entries whose 30-day window has expired.
 */
class TrashStore internal constructor(
    context: Context,
    private val prefsOverride: SharedPreferences?
) {
    constructor(context: Context) : this(context, null)

    private val appContext = context.applicationContext

    private val prefs: SharedPreferences by lazy {
        prefsOverride ?: run {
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
        }
    }

    fun loadActive(nowMs: Long = System.currentTimeMillis()): List<TrashedAccount> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        val parsed = runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val accObj = o.getJSONObject("account")
                val account = OnyxAccount(
                    id = accObj.getString("id"),
                    issuer = accObj.optString("issuer"),
                    accountName = accObj.optString("accountName"),
                    secret = accObj.getString("secret"),
                    algorithm = accObj.optString("algorithm", "SHA-1"),
                    digits = accObj.optInt("digits", 6),
                    period = accObj.optInt("period", 30),
                    addedDate = accObj.optString("addedDate", ""),
                    type = OnyxAccount.normalizeType(accObj.optString("type", OnyxAccount.TYPE_TOTP)),
                    counter = accObj.optLong("counter", 0L).coerceAtLeast(0L),
                    customIconPath = accObj.optString("customIconPath", "").takeIf { it.isNotBlank() },
                    customIconVersion = accObj.optInt("customIconVersion", 0).coerceAtLeast(0),
                    brandIconSuppressed = accObj.optBoolean("brandIconSuppressed", false),
                    displayName = accObj.optString("displayName", "")
                )
                val deletedAt = o.optLong("deletedAtMs", nowMs)
                val expiresAt = o.optLong("expiresAtMs", deletedAt + TrashedAccount.RETENTION_MS)
                TrashedAccount(account = account, deletedAtMs = deletedAt, expiresAtMs = expiresAt)
            }
        }.getOrDefault(emptyList())

        val active = parsed.filterNot { it.isExpired(nowMs) }
        if (active.size != parsed.size) {
            save(active)
        }
        return active
    }

    fun save(items: List<TrashedAccount>) {
        val arr = JSONArray()
        items.forEach { item ->
            val a = item.account
            arr.put(
                JSONObject().apply {
                    put("deletedAtMs", item.deletedAtMs)
                    put("expiresAtMs", item.expiresAtMs)
                    put(
                        "account",
                        JSONObject().apply {
                            put("id", a.id)
                            put("issuer", a.issuer)
                            put("accountName", a.accountName)
                            put("secret", a.secret)
                            put("algorithm", a.algorithm)
                            put("digits", a.digits)
                            put("period", a.period)
                            put("addedDate", a.addedDate)
                            put("type", OnyxAccount.normalizeType(a.type))
                            put("counter", a.counter.coerceAtLeast(0L))
                            if (!a.customIconPath.isNullOrBlank()) {
                                put("customIconPath", a.customIconPath)
                            }
                            if (a.customIconVersion != 0) {
                                put("customIconVersion", a.customIconVersion)
                            }
                            if (a.brandIconSuppressed) {
                                put("brandIconSuppressed", true)
                            }
                            if (a.displayName.isNotBlank()) {
                                put("displayName", a.displayName.trim())
                            }
                        }
                    )
                }
            )
        }
        prefs.edit().putString(KEY, arr.toString()).commit()
    }

    fun wipeAll() {
        prefs.edit().remove(KEY).clear().commit()
    }

    private companion object {
        const val SECURE_PREFS = "onyx_trash_secure"
        const val KEY = "trash_json"
    }
}
