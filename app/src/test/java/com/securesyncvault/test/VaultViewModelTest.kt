package com.securesyncvault.test

import com.securesyncvault.data.repository.VaultRepository
import com.securesyncvault.domain.model.*
import com.securesyncvault.logs.ActivityLogManager
import com.securesyncvault.utils.CryptoManager
import com.securesyncvault.viewmodel.VaultFilter
import com.securesyncvault.viewmodel.VaultViewModel
import io.mockk.*
import io.mockk.impl.annotations.MockK
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.util.Date

@OptIn(ExperimentalCoroutinesApi::class)
class VaultViewModelTest {

    @MockK lateinit var vaultRepository: VaultRepository
    @MockK lateinit var cryptoManager: CryptoManager
    @MockK lateinit var logManager: ActivityLogManager

    private lateinit var viewModel: VaultViewModel
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        MockKAnnotations.init(this, relaxUnitFun = true)
        Dispatchers.setMain(testDispatcher)
        every { vaultRepository.getAllItems() } returns flowOf(emptyList())
        every { vaultRepository.getConflictItems() } returns flowOf(emptyList())
        viewModel = VaultViewModel(vaultRepository, cryptoManager, logManager)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ─── Initial state ────────────────────────────────────────────────────

    @Test
    fun `initial state has empty items and ALL filter`() = runTest {
        val state = viewModel.uiState.first()
        assertTrue(state.items.isEmpty())
        assertEquals(VaultFilter.ALL, state.selectedFilter)
        assertFalse(state.isLoading)
        assertFalse(state.isSyncing)
    }

    // ─── Filter ───────────────────────────────────────────────────────────

    @Test
    fun `setFilter updates selectedFilter in uiState`() = runTest {
        every { vaultRepository.getItemsByType(VaultItemType.PASSWORD) } returns flowOf(emptyList())
        viewModel.setFilter(VaultFilter.PASSWORDS)
        assertEquals(VaultFilter.PASSWORDS, viewModel.uiState.first().selectedFilter)
    }

    @Test
    fun `setSearchQuery updates searchQuery in uiState`() = runTest {
        every { vaultRepository.searchItems(any()) } returns flowOf(emptyList())
        viewModel.setSearchQuery("github")
        assertEquals("github", viewModel.uiState.first().searchQuery)
    }

    // ─── CRUD ─────────────────────────────────────────────────────────────

    @Test
    fun `createPassword calls repository with correct params`() = runTest {
        val fakeItem = fakeVaultItem()
        every { cryptoManager.evaluatePasswordStrength(any()) } returns PasswordStrength.STRONG
        coEvery {
            vaultRepository.createPasswordItem(any(), any(), any(), any())
        } returns fakeItem
        viewModel.createPassword("GitHub", "Dev", listOf("work"), "user", "P@ss!", "https://github.com", null)
        coVerify { vaultRepository.createPasswordItem("GitHub", "Dev", listOf("work"), any()) }
    }

    @Test
    fun `deleteItem calls softDelete on repository`() = runTest {
        val item = fakeVaultItem()
        coEvery { vaultRepository.deleteItem(any()) } just Runs
        viewModel.deleteItem(item)
        coVerify { vaultRepository.deleteItem("item_1") }
    }

    @Test
    fun `toggleFavorite calls repository`() = runTest {
        coEvery { vaultRepository.toggleFavorite(any()) } just Runs
        viewModel.toggleFavorite(fakeVaultItem())
        coVerify { vaultRepository.toggleFavorite("item_1") }
    }

    // ─── Sync ─────────────────────────────────────────────────────────────

    @Test
    fun `syncNow sets isSyncing true then false on success`() = runTest {
        coEvery { vaultRepository.syncWithServer() } returns Result.success(
            SyncResult(1, 2, 0, emptyList())
        )
        viewModel.syncNow()
        val state = viewModel.uiState.first()
        assertFalse(state.isSyncing)
        assertNotNull(state.syncResult)
    }

    @Test
    fun `syncNow sets errorMessage on failure`() = runTest {
        coEvery { vaultRepository.syncWithServer() } returns Result.failure(Exception("Network error"))
        viewModel.syncNow()
        assertNotNull(viewModel.uiState.first().errorMessage)
        assertEquals("Network error", viewModel.uiState.first().errorMessage)
    }

    // ─── Password generator ───────────────────────────────────────────────

    @Test
    fun `generatePassword delegates to CryptoManager`() {
        every { cryptoManager.generateSecurePassword(any(), any(), any(), any(), any()) } returns "GeneratedPass!1"
        val result = viewModel.generatePassword(16)
        assertEquals("GeneratedPass!1", result)
    }

    @Test
    fun `evaluateStrength delegates to CryptoManager`() {
        every { cryptoManager.evaluatePasswordStrength("test") } returns PasswordStrength.WEAK
        val result = viewModel.evaluateStrength("test")
        assertEquals(PasswordStrength.WEAK, result)
    }

    // ─── Security dashboard ───────────────────────────────────────────────

    @Test
    fun `loadSecurityDashboard populates securityDashboard in uiState`() = runTest {
        val dashboard = SecurityDashboard(10, 2, 1, 0, 75, listOf("Strengthen weak passwords"))
        coEvery { vaultRepository.getSecurityDashboard() } returns dashboard
        viewModel.loadSecurityDashboard()
        assertEquals(dashboard, viewModel.uiState.first().securityDashboard)
    }

    // ─── clearError / clearSyncResult ─────────────────────────────────────

    @Test
    fun `clearError sets errorMessage to null`() = runTest {
        coEvery { vaultRepository.syncWithServer() } returns Result.failure(Exception("err"))
        viewModel.syncNow()
        viewModel.clearError()
        assertNull(viewModel.uiState.first().errorMessage)
    }

    @Test
    fun `clearSyncResult sets syncResult to null`() = runTest {
        coEvery { vaultRepository.syncWithServer() } returns Result.success(
            SyncResult(0, 0, 0, emptyList())
        )
        viewModel.syncNow()
        viewModel.clearSyncResult()
        assertNull(viewModel.uiState.first().syncResult)
    }

    // ─── Helper ───────────────────────────────────────────────────────────

    private fun fakeVaultItem() = VaultItem(
        id = "item_1", type = VaultItemType.PASSWORD,
        title = "GitHub", category = "Dev",
        createdAt = Date(), updatedAt = Date(),
        encryptedData = "iv:cipher", syncStatus = SyncStatus.PENDING_UPLOAD
    )
}
