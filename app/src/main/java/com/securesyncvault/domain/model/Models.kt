package com.securesyncvault.domain.model

import java.util.Date

// ─── Auth ───────────────────────────────────────────────────────────────────

data class User(
    val id: String,
    val email: String,
    val displayName: String,
    val createdAt: Date,
    val lastLoginAt: Date?
)

data class AuthToken(
    val accessToken: String,
    val refreshToken: String,
    val expiresAt: Long
) {
    val isExpired get() = System.currentTimeMillis() > expiresAt
}

sealed class AuthState {
    object Unauthenticated : AuthState()
    object BiometricRequired : AuthState()
    data class Authenticated(val user: User) : AuthState()
    data class Error(val message: String) : AuthState()
}

// ─── Vault Items ─────────────────────────────────────────────────────────────

enum class VaultItemType { PASSWORD, NOTE, FILE }

enum class SyncStatus { SYNCED, PENDING_UPLOAD, PENDING_DELETE, CONFLICT }

data class VaultItem(
    val id: String,
    val type: VaultItemType,
    val title: String,
    val category: String,
    val tags: List<String> = emptyList(),
    val isFavorite: Boolean = false,
    val createdAt: Date,
    val updatedAt: Date,
    val syncStatus: SyncStatus = SyncStatus.PENDING_UPLOAD,
    val version: Int = 1,
    // Type-specific encrypted fields
    val encryptedData: String,  // AES encrypted JSON blob
)

data class PasswordItem(
    val username: String,
    val password: String,
    val url: String?,
    val notes: String?,
    val passwordStrength: PasswordStrength
)

data class NoteItem(
    val content: String,
    val isMarkdown: Boolean = false
)

data class FileItem(
    val fileName: String,
    val fileSize: Long,
    val mimeType: String,
    val localPath: String?,
    val remoteUrl: String?
)

enum class PasswordStrength(val score: Int, val label: String) {
    VERY_WEAK(0, "Very Weak"),
    WEAK(1, "Weak"),
    FAIR(2, "Fair"),
    STRONG(3, "Strong"),
    VERY_STRONG(4, "Very Strong")
}

// ─── Activity Log ────────────────────────────────────────────────────────────

enum class LogAction {
    LOGIN, LOGOUT, ITEM_CREATED, ITEM_UPDATED, ITEM_DELETED,
    ITEM_VIEWED, SYNC_STARTED, SYNC_COMPLETED, SYNC_FAILED,
    EXPORT_DATA, IMPORT_DATA, PASSWORD_CHANGED, BIOMETRIC_AUTH
}

data class ActivityLog(
    val id: Long = 0,
    val action: LogAction,
    val itemId: String?,
    val itemTitle: String?,
    val timestamp: Date,
    val deviceInfo: String,
    val ipAddress: String?
)

// ─── Sync ────────────────────────────────────────────────────────────────────

data class SyncResult(
    val uploaded: Int,
    val downloaded: Int,
    val conflicts: Int,
    val errors: List<String>
)

data class ConflictResolution(
    val itemId: String,
    val useLocal: Boolean
)

// ─── Security Dashboard ──────────────────────────────────────────────────────

data class SecurityDashboard(
    val totalItems: Int,
    val weakPasswords: Int,
    val reusedPasswords: Int,
    val oldPasswords: Int,
    val overallScore: Int,
    val recommendations: List<String>
)

// ─── Onboarding ──────────────────────────────────────────────────────────────

data class OnboardingPage(
    val title: String,
    val subtitle: String,
    val iconRes: String,
    val accentColor: Long
)
