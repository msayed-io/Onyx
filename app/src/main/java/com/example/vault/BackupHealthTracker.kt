package com.example.vault

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.model.OnyxAccount
import java.security.MessageDigest

/**
 * Tracks real `.ox` backup history and manages the Keystore-encrypted Auto-Backup passphrase.
 *
 *  - Every account is fingerprinted with SHA-256 (issuer, name, secret, algorithm, digits, period).
 *  - Comparing current fingerprints against the last `.ox` export snapshot gives the exact count
 *    of new or modified accounts that have not been backed up yet.
 *  - Auto-Backup password is stored strictly in Android Keystore-backed EncryptedSharedPreferences
 *    so scheduled/immediate `.ox` backups use a password the user controls and can restore elsewhere.
 */
class BackupHealthTracker(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val secureAutoBackupPrefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            appContext,
            SECURE_AUTO_PREFS,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    enum class HealthLevel {
        NO_ACCOUNTS,
        NEVER_BACKED_UP,
        NEEDS_UPDATE,
        HEALTHY
    }

    data class Status(
        val level: HealthLevel,
        val totalAccounts: Int,
        val unbackedCount: Int,
        val lastBackupTimestampMs: Long,
        val lastBackupPath: String,
        val autoBackupEnabled: Boolean,
        val hasStoredAutoPassword: Boolean
    )

    var autoBackupEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_BACKUP_ENABLED, false)
        private set(value) = prefs.edit().putBoolean(KEY_AUTO_BACKUP_ENABLED, value).apply()

    var lastBackupTimestampMs: Long
        get() = prefs.getLong(KEY_LAST_BACKUP_TS, 0L)
        private set(value) = prefs.edit().putLong(KEY_LAST_BACKUP_TS, value).apply()

    var lastBackupPath: String
        get() = prefs.getString(KEY_LAST_BACKUP_PATH, "").orEmpty()
        private set(value) = prefs.edit().putString(KEY_LAST_BACKUP_PATH, value).apply()

    fun getAutoBackupPassword(): CharArray? {
        val raw = runCatching { secureAutoBackupPrefs.getString(KEY_AUTO_PASSWORD, null) }.getOrNull()
        return raw?.takeIf { it.isNotEmpty() }?.toCharArray()
    }

    fun hasStoredAutoBackupPassword(): Boolean =
        runCatching { !secureAutoBackupPrefs.getString(KEY_AUTO_PASSWORD, null).isNullOrEmpty() }.getOrDefault(false)

    fun enableAutoBackup(password: CharArray) {
        val value = String(password)
        secureAutoBackupPrefs.edit().putString(KEY_AUTO_PASSWORD, value).commit()
        autoBackupEnabled = true
        password.fill('\u0000')
    }

    fun disableAutoBackup() {
        autoBackupEnabled = false
        runCatching {
            secureAutoBackupPrefs.edit().remove(KEY_AUTO_PASSWORD).clear().commit()
        }
    }

    fun recordSuccessfulBackup(
        accounts: List<OnyxAccount>,
        backupPath: String,
        timestampMs: Long = System.currentTimeMillis()
    ) {
        val hashes = accounts.map { accountFingerprint(it) }.toSet()
        prefs.edit()
            .putLong(KEY_LAST_BACKUP_TS, timestampMs)
            .putString(KEY_LAST_BACKUP_PATH, backupPath)
            .putStringSet(KEY_BACKED_UP_HASHES, hashes)
            .putInt(KEY_LAST_BACKUP_COUNT, accounts.size)
            .apply()
    }

    fun evaluate(accounts: List<OnyxAccount>): Status {
        val lastTs = lastBackupTimestampMs
        val path = lastBackupPath
        val autoEnabled = autoBackupEnabled
        val hasPwd = hasStoredAutoBackupPassword()

        if (accounts.isEmpty()) {
            return Status(
                level = HealthLevel.NO_ACCOUNTS,
                totalAccounts = 0,
                unbackedCount = 0,
                lastBackupTimestampMs = lastTs,
                lastBackupPath = path,
                autoBackupEnabled = autoEnabled,
                hasStoredAutoPassword = hasPwd
            )
        }

        if (lastTs <= 0L) {
            return Status(
                level = HealthLevel.NEVER_BACKED_UP,
                totalAccounts = accounts.size,
                unbackedCount = accounts.size,
                lastBackupTimestampMs = 0L,
                lastBackupPath = "",
                autoBackupEnabled = autoEnabled,
                hasStoredAutoPassword = hasPwd
            )
        }

        val backedHashes = prefs.getStringSet(KEY_BACKED_UP_HASHES, emptySet()) ?: emptySet()
        val currentHashes = accounts.map { accountFingerprint(it) }
        val unbackedAccounts = currentHashes.count { it !in backedHashes }
        val lastCount = prefs.getInt(KEY_LAST_BACKUP_COUNT, backedHashes.size)
        val removedSinceBackup = accounts.size != lastCount && unbackedAccounts == 0

        val level = if (unbackedAccounts > 0 || removedSinceBackup) {
            HealthLevel.NEEDS_UPDATE
        } else {
            HealthLevel.HEALTHY
        }

        return Status(
            level = level,
            totalAccounts = accounts.size,
            unbackedCount = unbackedAccounts.coerceAtLeast(if (removedSinceBackup) 1 else 0),
            lastBackupTimestampMs = lastTs,
            lastBackupPath = path,
            autoBackupEnabled = autoEnabled,
            hasStoredAutoPassword = hasPwd
        )
    }

    fun shouldRunScheduledBackup(accounts: List<OnyxAccount>, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!autoBackupEnabled || accounts.isEmpty() || !hasStoredAutoBackupPassword()) return false
        val status = evaluate(accounts)
        if (status.level == HealthLevel.NEVER_BACKED_UP || status.level == HealthLevel.NEEDS_UPDATE) {
            return true
        }
        return (nowMs - status.lastBackupTimestampMs) >= SCHEDULED_INTERVAL_MS
    }

    fun clearHistoryOnWipe() {
        prefs.edit()
            .remove(KEY_LAST_BACKUP_TS)
            .remove(KEY_LAST_BACKUP_PATH)
            .remove(KEY_BACKED_UP_HASHES)
            .remove(KEY_LAST_BACKUP_COUNT)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "onyx_backup_health"
        private const val SECURE_AUTO_PREFS = "onyx_auto_backup_secure"
        private const val KEY_AUTO_BACKUP_ENABLED = "auto_backup_enabled"
        private const val KEY_LAST_BACKUP_TS = "last_backup_ts"
        private const val KEY_LAST_BACKUP_PATH = "last_backup_path"
        private const val KEY_BACKED_UP_HASHES = "backed_up_hashes"
        private const val KEY_LAST_BACKUP_COUNT = "last_backup_count"
        private const val KEY_AUTO_PASSWORD = "auto_backup_password"
        private const val SCHEDULED_INTERVAL_MS = 24L * 60L * 60L * 1000L

        fun accountFingerprint(account: OnyxAccount): String {
            val baseCore = "${account.id}|${account.issuer}|${account.accountName}|${account.secret}|${account.algorithm}|${account.digits}|${account.period}"
            val base = if (account.displayName.isNotBlank()) "$baseCore|${account.displayName.trim()}" else baseCore
            val raw = if (!account.isTotp || account.counter != 0L) {
                "$base|${OnyxAccount.normalizeType(account.type)}|${account.counter}"
            } else {
                base
            }
            val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }
    }
}
