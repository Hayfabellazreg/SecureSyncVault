package com.securesyncvault.data.remote.api

import com.securesyncvault.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.*

// ─── API Service Interface ────────────────────────────────────────────────────

interface SecureVaultApiService {

    // Auth
    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @POST("auth/refresh")
    suspend fun refreshToken(@Body request: RefreshTokenRequest): Response<AuthResponse>

    @POST("auth/logout")
    suspend fun logout(@Header("Authorization") token: String): Response<Unit>

    // Vault Items
    @GET("vault/items")
    suspend fun getItems(
        @Header("Authorization") token: String,
        @Query("since") sinceTimestamp: Long? = null
    ): Response<ItemsResponse>

    @POST("vault/items")
    suspend fun createItem(
        @Header("Authorization") token: String,
        @Body item: VaultItemDto
    ): Response<VaultItemDto>

    @PUT("vault/items/{id}")
    suspend fun updateItem(
        @Header("Authorization") token: String,
        @Path("id") id: String,
        @Body item: VaultItemDto
    ): Response<VaultItemDto>

    @DELETE("vault/items/{id}")
    suspend fun deleteItem(
        @Header("Authorization") token: String,
        @Path("id") id: String
    ): Response<Unit>

    // Bulk Sync
    @POST("vault/sync")
    suspend fun syncItems(
        @Header("Authorization") token: String,
        @Body request: SyncRequest
    ): Response<SyncResponse>

    // FCM Token
    @POST("notifications/token")
    suspend fun registerFcmToken(
        @Header("Authorization") token: String,
        @Body request: FcmTokenRequest
    ): Response<Unit>
}
