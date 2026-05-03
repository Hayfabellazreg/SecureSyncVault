package com.securesyncvault.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.securesyncvault.domain.model.SyncStatus
import com.securesyncvault.domain.model.VaultItemType
import java.util.Date

// ─── Converters ──────────────────────────────────────────────────────────────

class Converters {
    @TypeConverter fun fromDate(date: Date?): Long? = date?.time
    @TypeConverter fun toDate(ms: Long?): Date? = ms?.let { Date(it) }
    @TypeConverter fun fromStringList(list: List<String>): String = list.joinToString(",")
    @TypeConverter fun toStringList(str: String): List<String> =
        if (str.isBlank()) emptyList() else str.split(",")
    @TypeConverter fun fromSyncStatus(status: SyncStatus): String = status.name
    @TypeConverter fun toSyncStatus(name: String): SyncStatus = SyncStatus.valueOf(name)
    @TypeConverter fun fromItemType(type: VaultItemType): String = type.name
    @TypeConverter fun toItemType(name: String): VaultItemType = VaultItemType.valueOf(name)
}

// ─── Vault Item Entity ───────────────────────────────────────────────────────

@Entity(tableName = "vault_items")
@TypeConverters(Converters::class)
data class VaultItemEntity(
    @PrimaryKey val id: String,
    val type: VaultItemType,
    val title: String,
    val category: String,
    val tags: List<String>,
    val isFavorite: Boolean,
    val createdAt: Date,
    val updatedAt: Date,
    val syncStatus: SyncStatus,
    val version: Int,
    val encryptedData: String,   // AES encrypted JSON
    val isDeleted: Boolean = false
)

// ─── User Entity ─────────────────────────────────────────────────────────────

@Entity(tableName = "users")
@TypeConverters(Converters::class)
data class UserEntity(
    @PrimaryKey val id: String,
    val email: String,
    val displayName: String,
    val createdAt: Date,
    val lastLoginAt: Date?
)
