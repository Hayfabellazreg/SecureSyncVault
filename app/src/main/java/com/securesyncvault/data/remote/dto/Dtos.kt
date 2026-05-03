package com.securesyncvault.data.remote.dto

import com.google.gson.annotations.SerializedName
import com.securesyncvault.data.local.entities.VaultItemEntity
import com.securesyncvault.domain.model.SyncStatus
import com.securesyncvault.domain.model.VaultItemType
import java.util.Date

// ─── Auth DTOs ────────────────────────────────────────────────────────────────

data class RegisterRequest(
    val email: String,
    val password: String,       // Hashed SHA-256 before sending
    @SerializedName("display_name") val displayName: String
)

data class LoginRequest(
    val email: String,
    val password: String        // Hashed SHA-256 before sending
)

data class RefreshTokenRequest(
    @SerializedName("refresh_token") val refreshToken: String
)

data class AuthResponse(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("refresh_token") val refreshToken: String,
    @SerializedName("expires_in") val expiresIn: Long,
    val user: UserDto
)

data class UserDto(
    val id: String,
    val email: String,
    @SerializedName("display_name") val displayName: String,
    @SerializedName("created_at") val createdAt: Long,
    @SerializedName("last_login_at") val lastLoginAt: Long?
)

// ─── Vault DTOs ───────────────────────────────────────────────────────────────

data class VaultItemDto(
    val id: String,
    val type: String,
    val title: String,
    val category: String,
    val tags: List<String>,
    @SerializedName("is_favorite") val isFavorite: Boolean,
    @SerializedName("created_at") val createdAt: Long,
    @SerializedName("updated_at") val updatedAt: Long,
    val version: Int,
    @SerializedName("encrypted_data") val encryptedData: String,
    @SerializedName("is_deleted") val isDeleted: Boolean = false
) {
    fun toEntity() = VaultItemEntity(
        id = id,
        type = VaultItemType.valueOf(type),
        title = title,
        category = category,
        tags = tags,
        isFavorite = isFavorite,
        createdAt = Date(createdAt),
        updatedAt = Date(updatedAt),
        syncStatus = SyncStatus.SYNCED,
        version = version,
        encryptedData = encryptedData,
        isDeleted = isDeleted
    )
}

fun VaultItemEntity.toDto() = VaultItemDto(
    id = id,
    type = type.name,
    title = title,
    category = category,
    tags = tags,
    isFavorite = isFavorite,
    createdAt = createdAt.time,
    updatedAt = updatedAt.time,
    version = version,
    encryptedData = encryptedData,
    isDeleted = isDeleted
)

data class ItemsResponse(
    val items: List<VaultItemDto>,
    @SerializedName("server_timestamp") val serverTimestamp: Long
)

// ─── Sync DTOs ────────────────────────────────────────────────────────────────

data class SyncRequest(
    @SerializedName("local_items") val localItems: List<VaultItemDto>,
    @SerializedName("last_sync_timestamp") val lastSyncTimestamp: Long?
)

data class SyncResponse(
    @SerializedName("server_items") val serverItems: List<VaultItemDto>,
    @SerializedName("conflicts") val conflicts: List<ConflictDto>,
    @SerializedName("deleted_ids") val deletedIds: List<String>,
    @SerializedName("server_timestamp") val serverTimestamp: Long
)

data class ConflictDto(
    @SerializedName("item_id") val itemId: String,
    @SerializedName("local_version") val localVersion: Int,
    @SerializedName("server_version") val serverVersion: Int,
    @SerializedName("server_item") val serverItem: VaultItemDto
)

// ─── Notification DTOs ────────────────────────────────────────────────────────

data class FcmTokenRequest(
    @SerializedName("fcm_token") val fcmToken: String,
    @SerializedName("device_id") val deviceId: String,
    @SerializedName("device_name") val deviceName: String
)

// ─── Error DTO ────────────────────────────────────────────────────────────────

data class ApiError(
    val code: Int,
    val message: String,
    val details: Map<String, String>? = null
)
