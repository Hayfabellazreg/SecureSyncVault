package com.securesyncvault.data.local.dao

import androidx.room.*
import com.securesyncvault.data.local.entities.UserEntity
import com.securesyncvault.data.local.entities.VaultItemEntity
import com.securesyncvault.domain.model.SyncStatus
import com.securesyncvault.domain.model.VaultItemType
import kotlinx.coroutines.flow.Flow

// ─── Vault Item DAO ──────────────────────────────────────────────────────────

@Dao
interface VaultItemDao {

    @Query("SELECT * FROM vault_items WHERE isDeleted = 0 ORDER BY updatedAt DESC")
    fun getAllItems(): Flow<List<VaultItemEntity>>

    @Query("SELECT * FROM vault_items WHERE id = :id AND isDeleted = 0")
    suspend fun getItemById(id: String): VaultItemEntity?

    @Query("SELECT * FROM vault_items WHERE id = :id AND isDeleted = 0")
    fun getItemByIdFlow(id: String): Flow<VaultItemEntity?>

    @Query("SELECT * FROM vault_items WHERE type = :type AND isDeleted = 0 ORDER BY updatedAt DESC")
    fun getItemsByType(type: VaultItemType): Flow<List<VaultItemEntity>>

    @Query("SELECT * FROM vault_items WHERE category = :category AND isDeleted = 0 ORDER BY updatedAt DESC")
    fun getItemsByCategory(category: String): Flow<List<VaultItemEntity>>

    @Query("SELECT * FROM vault_items WHERE isFavorite = 1 AND isDeleted = 0 ORDER BY updatedAt DESC")
    fun getFavoriteItems(): Flow<List<VaultItemEntity>>

    @Query("""
        SELECT * FROM vault_items 
        WHERE isDeleted = 0 
        AND (title LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%')
        ORDER BY updatedAt DESC
    """)
    fun searchItems(query: String): Flow<List<VaultItemEntity>>

    @Query("SELECT * FROM vault_items WHERE syncStatus != 'SYNCED'")
    suspend fun getPendingSyncItems(): List<VaultItemEntity>

    @Query("SELECT * FROM vault_items WHERE syncStatus = 'CONFLICT'")
    fun getConflictItems(): Flow<List<VaultItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: VaultItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<VaultItemEntity>)

    @Update
    suspend fun updateItem(item: VaultItemEntity)

    @Query("UPDATE vault_items SET syncStatus = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: SyncStatus)

    @Query("UPDATE vault_items SET syncStatus = 'SYNCED' WHERE id IN (:ids)")
    suspend fun markAsSynced(ids: List<String>)

    @Query("UPDATE vault_items SET isDeleted = 1, syncStatus = 'PENDING_DELETE' WHERE id = :id")
    suspend fun softDelete(id: String)

    @Query("DELETE FROM vault_items WHERE id = :id")
    suspend fun hardDelete(id: String)

    @Query("SELECT DISTINCT category FROM vault_items WHERE isDeleted = 0")
    fun getAllCategories(): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM vault_items WHERE isDeleted = 0")
    fun getTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM vault_items WHERE isDeleted = 0 AND type = :type")
    fun getCountByType(type: VaultItemType): Flow<Int>

    @Query("DELETE FROM vault_items")
    suspend fun deleteAll()
}

// ─── User DAO ────────────────────────────────────────────────────────────────

@Dao
interface UserDao {
    @Query("SELECT * FROM users LIMIT 1")
    fun getCurrentUser(): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Query("DELETE FROM users")
    suspend fun deleteAll()
}
