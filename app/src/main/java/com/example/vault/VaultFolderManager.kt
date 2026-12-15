package com.example.vault

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.example.R

/**
 * Manages the user-granted "Onyx" folder (Storage Access Framework, persisted permission).
 * The user picks a location once; we create/reuse a sub-folder named "Onyx" inside it.
 */
class VaultFolderManager(private val context: Context) {
    private val prefs = context.getSharedPreferences("onyx_vault", Context.MODE_PRIVATE)

    val grantedTreeUri: Uri?
        get() = prefs.getString(KEY_TREE, null)?.let(Uri::parse)?.takeIf { uri ->
            context.contentResolver.persistedUriPermissions.any { it.uri == uri && it.isWritePermission }
        }

    fun persistTree(uri: Uri) {
        context.contentResolver.takePersistableUriPermission(
            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        )
        prefs.edit().putString(KEY_TREE, uri.toString()).apply()
    }

    /** Returns (creating if needed) the official "Onyx" folder inside the granted tree. */
    fun onyxFolder(): DocumentFile? {
        val root = grantedTreeUri?.let { DocumentFile.fromTreeUri(context, it) } ?: return null
        return root.findFile(FOLDER_NAME)?.takeIf { it.isDirectory } ?: root.createDirectory(FOLDER_NAME)
    }

    /** Writes a new timestamped vault file; returns the human-readable path or null. */
    fun writeVault(bytes: ByteArray, fileName: String = OnyxVault.defaultFileName()): String? {
        val folder = onyxFolder() ?: return null
        val file = folder.createFile(OnyxVault.MIME_TYPE, fileName) ?: return null
        context.contentResolver.openOutputStream(file.uri, "w")?.use { it.write(bytes) } ?: return null
        return "$FOLDER_NAME/${file.name ?: fileName}"
    }

    /**
     * Updates a dedicated rotating auto-backup `.ox` file inside the Onyx folder so automatic
     * backups on account edits stay fresh without cluttering the user's folder.
     */
    fun writeAutoBackup(bytes: ByteArray, fileName: String = AUTO_BACKUP_FILE_NAME): String? {
        val folder = onyxFolder() ?: return null
        val existing = folder.findFile(fileName)?.takeIf { it.isFile }
        if (existing != null) {
            val truncated = runCatching {
                context.contentResolver.openOutputStream(existing.uri, "wt")?.use { it.write(bytes) } != null
            }.getOrDefault(false)
            if (truncated) return "$FOLDER_NAME/${existing.name ?: fileName}"
            existing.delete()
        }
        val created = folder.createFile(OnyxVault.MIME_TYPE, fileName) ?: return null
        context.contentResolver.openOutputStream(created.uri, "w")?.use { it.write(bytes) } ?: return null
        return "$FOLDER_NAME/${created.name ?: fileName}"
    }

    fun readBytes(uri: Uri): ByteArray =
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw OnyxVault.VaultException(context.getString(R.string.vault_error_read_file))

    companion object {
        const val FOLDER_NAME = "Onyx"
        const val AUTO_BACKUP_FILE_NAME = "Onyx-AutoBackup.ox"
        private const val KEY_TREE = "tree_uri"
    }
}
