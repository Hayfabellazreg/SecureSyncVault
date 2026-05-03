package com.securesyncvault.test

import com.google.gson.Gson
import com.securesyncvault.data.local.dao.VaultItemDao
import com.securesyncvault.data.local.entities.VaultItemEntity
import com.securesyncvault.data.remote.api.SecureVaultApiService
import com.securesyncvault.data.remote.dto.SyncResponse
import com.securesyncvault.data.repository.AuthRepository
import com.securesyncvault.data.repository.VaultRepository
import com.securesyncvault.domain.model.*
import com.securesyncvault.utils.CryptoManager
import com.securesyncvault.utils.PreferencesManager
import io.mockk.*
import io.mockk.impl.annotations.MockK
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.util.Date

@OptIn(ExperimentalCoroutinesApi::class)
class VaultRepositoryTest {

    @MockK lateinit var vaultItemDao: VaultItemDao
    @MockK lateinit var api: SecureVaultApiService
    @MockK lateinit var cryptoManager: CryptoManager
    @MockK lateinit var preferencesManager: PreferencesManager
    @MockK lateinit var authRepository: AuthRepository

    private lateinit var repo: VaultRepository
    private val gson = Gson()

    @Before
    fun setUp() {
        MockKAnnotations.init(this, relaxUnitFun = true)
        repo = VaultRepository(vaultItemDao, api, cryptoManager, preferencesManager, authRepository, gson)
    }

    // ─── Decrypt helpers ──────────────────────────────────────────────────

    @Test
    fun `decryptPasswordItem returns null on bad encrypted data`() {
        every { cryptoManager.decryptFromString(any()) } throws Exception("Bad key")
        val item = fakeVaultItem(VaultItemType.PASSWORD)
        val result = repo.decryptPasswordItem(item)
        assertNull(result)
    }

    @Test
    fun `decryptPasswordItem returns PasswordItem on valid data`() {
        val pwd = PasswordItem("user@test.com", "P@ssw0rd!", "https://test.com", null, PasswordStrength.STRONG)
        every { cryptoManager.decryptFromString(any()) } returns gson.toJson(pwd)
        val result = repo.decryptPasswordItem(fakeVaultItem(VaultItemType.PASSWORD))
        assertNotNull(result)
        assertEquals("user@test.com", result!!.username)
    }

    @Test
    fun `decryptNoteItem returns NoteItem on valid data`() {
        val note = NoteItem("My secret note", false)
        every { cryptoManager.decryptFromString(any()) } returns gson.toJson(note)
        val result = repo.decryptNoteItem(fakeVaultItem(VaultItemType.NOTE))
        assertNotNull(result)
        assertEquals("My secret note", result!!.content)
    }

    // ─── Create items ─────────────────────────────────────────────────────

    @Test
    fun `createPasswordItem inserts entity with PENDING_UPLOAD status`() = runTest {
        every { cryptoManager.encryptToString(any()) } returns "iv:ciphertext"
        coEvery { vaultItemDao.insertItem(any()) } just Runs
        val result = repo.createPasswordItem(
            "GitHub", "Dev", listOf("work"),
            PasswordItem("user", "pass", null, null, PasswordStrength.WEAK)
        )
        assertEquals("GitHub", result.title)
        assertEquals(SyncStatus.PENDING_UPLOAD, result.syncStatus)
        coVerify { vaultItemDao.insertItem(match { it.syncStatus == SyncStatus.PENDING_UPLOAD }) }
    }

    @Test
    fun `createNoteItem encrypts content`() = runTest {
        every { cryptoManager.encryptToString(any()) } returns "iv:ciphertext"
        coEvery { vaultItemDao.insertItem(any()) } just Runs
        repo.createNoteItem("My Note", "Personal", emptyList(), NoteItem("Content", false))
        verify { cryptoManager.encryptToString(any()) }
    }

    // ─── Toggle favorite ──────────────────────────────────────────────────

    @Test
    fun `toggleFavorite flips isFavorite flag`() = runTest {
        val entity = fakeEntity("id_1", isFavorite = false)
        coEvery { vaultItemDao.getItemById("id_1") } returns entity
        coEvery { vaultItemDao.updateItem(any()) } just Runs
        repo.toggleFavorite("id_1")
        coVerify { vaultItemDao.updateItem(match { it.isFavorite == true }) }
    }

    // ─── Security dashboard ───────────────────────────────────────────────

    @Test
    fun `getSecurityDashboard returns 100 score for empty vault`() = runTest {
        every { vaultItemDao.getAllItems() } returns flowOf(emptyList())
        val dashboard = repo.getSecurityDashboard()
        assertEquals(100, dashboard.overallScore)
        assertEquals(0, dashboard.totalItems)
    }

    @Test
    fun `getSecurityDashboard penalises weak passwords`() = runTest {
        val weakPwd = PasswordItem("u", "abc", null, null, PasswordStrength.VERY_WEAK)
        every { cryptoManager.decryptFromString(any()) } returns gson.toJson(weakPwd)
        every { vaultItemDao.getAllItems() } returns flowOf(listOf(fakeEntity("id_1")))
        val dashboard = repo.getSecurityDashboard()
        assertTrue(dashboard.overallScore < 100)
        assertTrue(dashboard.weakPasswords > 0)
    }

    // ─── Resolve conflict ─────────────────────────────────────────────────

    @Test
    fun `resolveConflict useLocal marks PENDING_UPLOAD`() = runTest {
        coEvery { vaultItemDao.updateSyncStatus(any(), any()) } just Runs
        repo.resolveConflict("id_1", useLocal = true)
        coVerify { vaultItemDao.updateSyncStatus("id_1", SyncStatus.PENDING_UPLOAD) }
    }

    @Test
    fun `resolveConflict useServer marks SYNCED`() = runTest {
        coEvery { vaultItemDao.updateSyncStatus(any(), any()) } just Runs
        repo.resolveConflict("id_1", useLocal = false)
        coVerify { vaultItemDao.updateSyncStatus("id_1", SyncStatus.SYNCED) }
    }

    // ─── Helpers ─────────────────────────────────────────────────────────

    private fun fakeVaultItem(type: VaultItemType) = VaultItem(
        id = "id_1", type = type, title = "Test", category = "Cat",
        createdAt = Date(), updatedAt = Date(),
        encryptedData = "iv:cipher", syncStatus = SyncStatus.SYNCED
    )

    private fun fakeEntity(id: String, isFavorite: Boolean = false) = VaultItemEntity(
        id = id, type = VaultItemType.PASSWORD, title = "Test",
        category = "Cat", tags = emptyList(), isFavorite = isFavorite,
        createdAt = Date(), updatedAt = Date(),
        syncStatus = SyncStatus.PENDING_UPLOAD, version = 1,
        encryptedData = "iv:cipher"
    )
}
