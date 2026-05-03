package com.securesyncvault.data.repository

import android.content.Context
import android.net.Uri
import com.google.gson.Gson
import com.securesyncvault.data.local.dao.VaultItemDao
import com.securesyncvault.data.local.entities.VaultItemEntity
import com.securesyncvault.data.remote.api.SecureVaultApiService
import com.securesyncvault.data.remote.dto.SyncRequest
import com.securesyncvault.data.remote.dto.toDto
import com.securesyncvault.domain.model.*
import com.securesyncvault.utils.CryptoManager
import com.securesyncvault.utils.PreferencesManager
import com.securesyncvault.utils.SmartFeaturesManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Date
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VaultRepository @Inject constructor(
    private val vaultItemDao: VaultItemDao,
    private val api: SecureVaultApiService,
    private val cryptoManager: CryptoManager,
    private val preferencesManager: PreferencesManager,
    private val authRepository: AuthRepository,
    private val smartFeaturesManager: SmartFeaturesManager,
    @ApplicationContext private val context: Context,
    private val gson: Gson
) {

    // ─── Local Reads ──────────────────────────────────────────────────────

    fun getAllItems(): Flow<List<VaultItem>> =
        vaultItemDao.getAllItems().map { entities -> entities.map { it.toDomain() } }

    fun getItemsByType(type: VaultItemType): Flow<List<VaultItem>> =
        vaultItemDao.getItemsByType(type).map { it.map { e -> e.toDomain() } }

    fun getFavoriteItems(): Flow<List<VaultItem>> =
        vaultItemDao.getFavoriteItems().map { it.map { e -> e.toDomain() } }

    fun searchItems(query: String): Flow<List<VaultItem>> =
        vaultItemDao.searchItems(query).map { it.map { e -> e.toDomain() } }

    fun getAllCategories(): Flow<List<String>> = vaultItemDao.getAllCategories()

    fun getConflictItems(): Flow<List<VaultItem>> =
        vaultItemDao.getConflictItems().map { it.map { e -> e.toDomain() } }

    suspend fun getItemById(id: String): VaultItem? =
        vaultItemDao.getItemById(id)?.toDomain()

    fun getItemByIdFlow(id: String): Flow<VaultItem?> =
        vaultItemDao.getItemByIdFlow(id).map { it?.toDomain() }

    // ─── Decrypt Typed Data ──────────────────────────────────────────────

    fun decryptPasswordItem(item: VaultItem): PasswordItem? {
        return try {
            val json = cryptoManager.decryptFromString(item.encryptedData)
            gson.fromJson(json, PasswordItem::class.java)
        } catch (e: Exception) { null }
    }

    fun decryptNoteItem(item: VaultItem): NoteItem? {
        return try {
            val json = cryptoManager.decryptFromString(item.encryptedData)
            gson.fromJson(json, NoteItem::class.java)
        } catch (e: Exception) { null }
    }

    fun decryptFileItem(item: VaultItem): FileItem? {
        return try {
            val json = cryptoManager.decryptFromString(item.encryptedData)
            gson.fromJson(json, FileItem::class.java)
        } catch (e: Exception) { null }
    }

    // ─── CRUD (Offline-First) ─────────────────────────────────────────────

    suspend fun createPasswordItem(
        title: String,
        category: String,
        tags: List<String>,
        passwordData: PasswordItem
    ): VaultItem {
        val json = gson.toJson(passwordData)
        val encryptedData = cryptoManager.encryptToString(json)
        return saveItem(title, VaultItemType.PASSWORD, category, tags, encryptedData)
    }

    suspend fun createNoteItem(
        title: String,
        category: String,
        tags: List<String>,
        noteData: NoteItem
    ): VaultItem {
        val json = gson.toJson(noteData)
        val encryptedData = cryptoManager.encryptToString(json)
        return saveItem(title, VaultItemType.NOTE, category, tags, encryptedData)
    }

    suspend fun createFileItem(
        title: String,
        category: String,
        tags: List<String>,
        fileData: FileItem,
        uri: Uri? = null
    ): VaultItem {
        val mergedTags = mutableListOf<String>()
        mergedTags.addAll(tags)
        
        var ocrText: String? = null
        if (uri != null && (fileData.mimeType.startsWith("image/"))) {
            smartFeaturesManager.getTags(context, uri).forEach { tag ->
                if (!mergedTags.contains(tag)) mergedTags.add(tag)
            }
            ocrText = smartFeaturesManager.extractText(context, uri)
        }

        val json = gson.toJson(fileData)
        val encryptedData = cryptoManager.encryptToString(json)
        
        // We could also save OCR text separately to enable search, 
        // using the content field in VaultItemEntity.
        val item = saveItem(title, VaultItemType.FILE, category, mergedTags, encryptedData)
        return item
    }

    private suspend fun saveItem(
        title: String,
        type: VaultItemType,
        category: String,
        tags: List<String>,
        encryptedData: String
    ): VaultItem {
        val now = Date()
        val entity = VaultItemEntity(
            id = UUID.randomUUID().toString(),
            type = type,
            title = title,
            category = category,
            tags = tags,
            isFavorite = false,
            createdAt = now,
            updatedAt = now,
            syncStatus = SyncStatus.PENDING_UPLOAD,
            version = 1,
            encryptedData = encryptedData
        )
        vaultItemDao.insertItem(entity)
        return entity.toDomain()
    }

    suspend fun updateItem(item: VaultItem, newEncryptedData: String? = null): VaultItem {
        val existing = vaultItemDao.getItemById(item.id) ?: throw Exception("Item not found")
        val updated = existing.copy(
            title = item.title,
            category = item.category,
            tags = item.tags,
            isFavorite = item.isFavorite,
            updatedAt = Date(),
            syncStatus = SyncStatus.PENDING_UPLOAD,
            version = existing.version + 1,
            encryptedData = newEncryptedData ?: existing.encryptedData
        )
        vaultItemDao.updateItem(updated)
        return updated.toDomain()
    }

    suspend fun toggleFavorite(id: String) {
        val item = vaultItemDao.getItemById(id) ?: return
        vaultItemDao.updateItem(item.copy(
            isFavorite = !item.isFavorite,
            syncStatus = SyncStatus.PENDING_UPLOAD,
            updatedAt = Date()
        ))
    }

    suspend fun deleteItem(id: String) {
        vaultItemDao.softDelete(id)
    }

    // ─── Sync Logic ──────────────────────────────────────────────────────

    suspend fun syncWithServer(): Result<SyncResult> {
        return try {
            val token = authRepository.getValidToken()
                ?: return Result.failure(Exception("Not authenticated"))

            val pendingItems = vaultItemDao.getPendingSyncItems()
            val lastSync = preferencesManager.lastSyncTimestamp.first()

            val syncRequest = SyncRequest(
                localItems = pendingItems.map { it.toDto() },
                lastSyncTimestamp = lastSync
            )

            val response = api.syncItems("Bearer $token", syncRequest)
            if (!response.isSuccessful) {
                return Result.failure(Exception("Sync failed: ${response.code()}"))
            }

            val syncResponse = response.body()!!
            val errors = mutableListOf<String>()

            // Process server items
            syncResponse.serverItems.forEach { dto ->
                val existing = vaultItemDao.getItemById(dto.id)
                if (existing == null || dto.version > existing.version) {
                    vaultItemDao.insertItem(dto.toEntity())
                }
            }

            // Handle deletions
            syncResponse.deletedIds.forEach { id ->
                vaultItemDao.hardDelete(id)
            }

            // Handle conflicts — mark as conflict for user to resolve
            syncResponse.conflicts.forEach { conflict ->
                vaultItemDao.updateSyncStatus(conflict.itemId, SyncStatus.CONFLICT)
                errors.add("Conflict on item: ${conflict.itemId}")
            }

            // Mark local pending items as synced
            val syncedIds = pendingItems
                .filter { item -> syncResponse.conflicts.none { it.itemId == item.id } }
                .map { it.id }
            if (syncedIds.isNotEmpty()) vaultItemDao.markAsSynced(syncedIds)

            preferencesManager.updateLastSyncTimestamp(syncResponse.serverTimestamp)

            Result.success(SyncResult(
                uploaded = pendingItems.size - syncResponse.conflicts.size,
                downloaded = syncResponse.serverItems.size,
                conflicts = syncResponse.conflicts.size,
                errors = errors
            ))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resolveConflict(itemId: String, useLocal: Boolean) {
        if (useLocal) {
            vaultItemDao.updateSyncStatus(itemId, SyncStatus.PENDING_UPLOAD)
        } else {
            // Server version was already saved during sync; just mark as synced
            vaultItemDao.updateSyncStatus(itemId, SyncStatus.SYNCED)
        }
    }

    // ─── Security Dashboard ──────────────────────────────────────────────

    suspend fun getSecurityDashboard(): SecurityDashboard {
        val allItems = vaultItemDao.getAllItems().first()
        val passwords = allItems.filter { it.type == VaultItemType.PASSWORD }
        val decryptedPasswords = passwords.mapNotNull { entity ->
            try {
                val json = cryptoManager.decryptFromString(entity.encryptedData)
                gson.fromJson(json, PasswordItem::class.java)
            } catch (e: Exception) { null }
        }

        val weak = decryptedPasswords.count {
            it.passwordStrength.score <= 1
        }
        val reused = decryptedPasswords
            .groupBy { it.password }
            .filter { it.value.size > 1 }
            .size

        val score = when {
            allItems.isEmpty() -> 100
            else -> maxOf(0, 100 - (weak * 10) - (reused * 5))
        }

        val recommendations = mutableListOf<String>()
        if (weak > 0) recommendations.add("$weak password(s) are too weak")
        if (reused > 0) recommendations.add("$reused password(s) are reused across accounts")
        if (recommendations.isEmpty()) recommendations.add("Your vault security looks great!")

        return SecurityDashboard(
            totalItems = allItems.size,
            weakPasswords = weak,
            reusedPasswords = reused,
            oldPasswords = 0,
            overallScore = score,
            recommendations = recommendations
        )
    }

    // ─── Entity → Domain Mapping ─────────────────────────────────────────

    private fun VaultItemEntity.toDomain() = VaultItem(
        id = id,
        type = type,
        title = title,
        category = category,
        tags = tags,
        isFavorite = isFavorite,
        createdAt = createdAt,
        updatedAt = updatedAt,
        syncStatus = syncStatus,
        version = version,
        encryptedData = encryptedData
    )

    suspend fun wipeAllData() {
        vaultItemDao.deleteAll()
        preferencesManager.clearAll()
    }
}
