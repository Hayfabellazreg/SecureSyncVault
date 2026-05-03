package com.securesyncvault.utils

import android.content.Context
import android.net.Uri
import com.google.gson.Gson
import com.securesyncvault.data.local.dao.VaultItemDao
import com.securesyncvault.data.local.entities.VaultItemEntity
import com.securesyncvault.domain.model.SyncStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import javax.inject.Inject
import javax.inject.Singleton

data class VaultExport(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val items: List<VaultItemEntity>
)

@Singleton
class ExportImportManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val vaultItemDao: VaultItemDao,
    private val cryptoManager: CryptoManager,
    private val gson: Gson
) {

    // ─── Export ──────────────────────────────────────────────────────────

    /**
     * Exports the entire vault to a JSON file at [uri].
     * Items are already AES-encrypted at rest — the export wraps them in an
     * outer envelope that is itself AES-encrypted with a user-supplied passphrase.
     */
    suspend fun exportToUri(uri: Uri, passphrase: String): Result<Int> {
        return try {
            val items = vaultItemDao.getAllItems().first()
            val export = VaultExport(items = items)
            val json = gson.toJson(export)

            // Double-encrypt with passphrase-derived alias
            val passphraseAlias = deriveExportKeyAlias(passphrase)
            val encrypted = cryptoManager.encryptToString(json, passphraseAlias)

            context.contentResolver.openOutputStream(uri)?.use { out ->
                OutputStreamWriter(out, Charsets.UTF_8).use { writer ->
                    writer.write(encrypted)
                }
            } ?: return Result.failure(Exception("Cannot open output stream"))

            Result.success(items.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─── Import ──────────────────────────────────────────────────────────

    /**
     * Imports vault items from an encrypted JSON file at [uri].
     * Existing items are NOT overwritten — only new IDs are inserted.
     * Conflicts (same ID, different version) keep the local copy unless
     * [overwriteExisting] is true.
     */
    suspend fun importFromUri(
        uri: Uri,
        passphrase: String,
        overwriteExisting: Boolean = false
    ): Result<ImportStats> {
        return try {
            val encrypted = context.contentResolver.openInputStream(uri)?.use { inp ->
                InputStreamReader(inp, Charsets.UTF_8).readText()
            } ?: return Result.failure(Exception("Cannot open input stream"))

            val passphraseAlias = deriveExportKeyAlias(passphrase)
            val json = cryptoManager.decryptFromString(encrypted, passphraseAlias)
            val export = gson.fromJson(json, VaultExport::class.java)

            var inserted = 0
            var skipped = 0
            var updated = 0

            for (item in export.items) {
                val existing = vaultItemDao.getItemById(item.id)
                when {
                    existing == null -> {
                        vaultItemDao.insertItem(item.copy(syncStatus = SyncStatus.PENDING_UPLOAD))
                        inserted++
                    }
                    overwriteExisting && item.version > existing.version -> {
                        vaultItemDao.updateItem(item.copy(syncStatus = SyncStatus.PENDING_UPLOAD))
                        updated++
                    }
                    else -> skipped++
                }
            }

            Result.success(ImportStats(inserted, updated, skipped))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─── Helpers ─────────────────────────────────────────────────────────

    /**
     * Derives a deterministic keystore alias from the export passphrase.
     * A proper implementation would use PBKDF2 to derive a key; for the
     * Android Keystore we hash the passphrase into an alias and create a
     * unique key per passphrase.
     */
    private fun deriveExportKeyAlias(passphrase: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(passphrase.toByteArray(Charsets.UTF_8))
        val hex = hash.joinToString("") { "%02x".format(it) }
        return "export_key_${hex.take(16)}"
    }
}

data class ImportStats(
    val inserted: Int,
    val updated: Int,
    val skipped: Int
)
