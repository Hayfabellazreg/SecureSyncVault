package com.securesyncvault.test

import com.google.gson.Gson
import com.securesyncvault.data.remote.api.SecureVaultApiService
import com.securesyncvault.data.remote.dto.AuthResponse
import com.securesyncvault.data.remote.dto.UserDto
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Integration tests for the API service layer using MockWebServer.
 * No Android context needed — pure JVM test.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ApiServiceTest {

    private lateinit var server: MockWebServer
    private lateinit var api: SecureVaultApiService
    private val gson = Gson()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient())
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(SecureVaultApiService::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    // ─── Auth ─────────────────────────────────────────────────────────────

    @Test
    fun `login returns AuthResponse on 200`() = runTest {
        val fakeResponse = AuthResponse(
            accessToken = "eyJhbGciOiJIUzI1NiJ9.test",
            refreshToken = "refresh_token_123",
            expiresIn = 3600L,
            user = UserDto(
                id = "user_1",
                email = "test@example.com",
                displayName = "Test User",
                createdAt = System.currentTimeMillis(),
                lastLoginAt = System.currentTimeMillis()
            )
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(gson.toJson(fakeResponse))
                .addHeader("Content-Type", "application/json")
        )
        val response = api.login(
            com.securesyncvault.data.remote.dto.LoginRequest("test@example.com", "hashed_password")
        )
        assertTrue(response.isSuccessful)
        assertEquals("eyJhbGciOiJIUzI1NiJ9.test", response.body()?.accessToken)

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/auth/login", request.path)
    }

    @Test
    fun `login returns 401 on wrong credentials`() = runTest {
        server.enqueue(MockResponse().setResponseCode(401))
        val response = api.login(
            com.securesyncvault.data.remote.dto.LoginRequest("bad@email.com", "wrong")
        )
        assertFalse(response.isSuccessful)
        assertEquals(401, response.code())
    }

    @Test
    fun `register returns 201 on success`() = runTest {
        val fakeResponse = AuthResponse(
            accessToken = "access_token",
            refreshToken = "refresh_token",
            expiresIn = 3600L,
            user = UserDto("id_1", "new@email.com", "New User", System.currentTimeMillis(), null)
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setBody(gson.toJson(fakeResponse))
                .addHeader("Content-Type", "application/json")
        )
        val response = api.register(
            com.securesyncvault.data.remote.dto.RegisterRequest("new@email.com", "hashed", "New User")
        )
        // 201 is still isSuccessful (2xx)
        assertTrue(response.isSuccessful)
    }

    // ─── Vault sync ───────────────────────────────────────────────────────

    @Test
    fun `syncItems sends Authorization header`() = runTest {
        val fakeSync = com.securesyncvault.data.remote.dto.SyncResponse(
            serverItems = emptyList(),
            conflicts = emptyList(),
            deletedIds = emptyList(),
            serverTimestamp = System.currentTimeMillis()
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(gson.toJson(fakeSync))
                .addHeader("Content-Type", "application/json")
        )
        api.syncItems(
            "Bearer test_token",
            com.securesyncvault.data.remote.dto.SyncRequest(emptyList(), null)
        )
        val request = server.takeRequest()
        assertEquals("Bearer test_token", request.getHeader("Authorization"))
        assertEquals("/vault/sync", request.path)
    }

    @Test
    fun `syncItems returns conflicts correctly`() = runTest {
        val conflictItem = com.securesyncvault.data.remote.dto.VaultItemDto(
            id = "conflict_id",
            type = "PASSWORD",
            title = "Conflicted Item",
            category = "Work",
            tags = emptyList(),
            isFavorite = false,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            version = 3,
            encryptedData = "iv:cipher"
        )
        val conflict = com.securesyncvault.data.remote.dto.ConflictDto(
            itemId = "conflict_id",
            localVersion = 2,
            serverVersion = 3,
            serverItem = conflictItem
        )
        val fakeSync = com.securesyncvault.data.remote.dto.SyncResponse(
            serverItems = emptyList(),
            conflicts = listOf(conflict),
            deletedIds = emptyList(),
            serverTimestamp = System.currentTimeMillis()
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(gson.toJson(fakeSync))
                .addHeader("Content-Type", "application/json")
        )
        val response = api.syncItems(
            "Bearer token",
            com.securesyncvault.data.remote.dto.SyncRequest(emptyList(), null)
        )
        assertTrue(response.isSuccessful)
        assertEquals(1, response.body()?.conflicts?.size)
        assertEquals("conflict_id", response.body()?.conflicts?.first()?.itemId)
    }

    // ─── Token refresh ────────────────────────────────────────────────────

    @Test
    fun `refreshToken returns new tokens`() = runTest {
        val fakeResponse = AuthResponse(
            accessToken = "new_access_token",
            refreshToken = "new_refresh_token",
            expiresIn = 3600L,
            user = UserDto("id_1", "user@test.com", "User", System.currentTimeMillis(), null)
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(gson.toJson(fakeResponse))
                .addHeader("Content-Type", "application/json")
        )
        val response = api.refreshToken(
            com.securesyncvault.data.remote.dto.RefreshTokenRequest("old_refresh_token")
        )
        assertTrue(response.isSuccessful)
        assertEquals("new_access_token", response.body()?.accessToken)
    }
}
