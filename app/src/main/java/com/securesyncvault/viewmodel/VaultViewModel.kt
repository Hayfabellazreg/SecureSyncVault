package com.securesyncvault.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.securesyncvault.data.repository.VaultRepository
import com.securesyncvault.domain.model.*
import com.securesyncvault.logs.ActivityLogManager
import com.securesyncvault.utils.CryptoManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import javax.inject.Inject

data class VaultUiState(
    val items: List<VaultItem> = emptyList(),
    val isLoading: Boolean = false,
    val isSyncing: Boolean = false,
    val errorMessage: String? = null,
    val syncResult: SyncResult? = null,
    val securityDashboard: SecurityDashboard? = null,
    val selectedFilter: VaultFilter = VaultFilter.ALL,
    val searchQuery: String = "",
    val conflictItems: List<VaultItem> = emptyList()
)

enum class VaultFilter { ALL, PASSWORDS, NOTES, FILES, FAVORITES }

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class VaultViewModel @Inject constructor(
    private val vaultRepository: VaultRepository,
    private val cryptoManager: CryptoManager,
    private val logManager: ActivityLogManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(VaultUiState())
    val uiState: StateFlow<VaultUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    private val _selectedFilter = MutableStateFlow(VaultFilter.ALL)

    private val _activityLogs = MutableStateFlow<List<ActivityLog>>(emptyList())
    val activityLogs: StateFlow<List<ActivityLog>> = _activityLogs.asStateFlow()

    init {
        observeItems()
        observeConflicts()
        loadActivityLogs()
    }

    fun loadActivityLogs() {
        viewModelScope.launch(Dispatchers.IO) {
            val logs = logManager.getRecentLogs(100)
            _activityLogs.value = logs
        }
    }

    fun getItem(id: String): Flow<VaultItem?> = vaultRepository.getItemByIdFlow(id)

    private fun observeItems() {
        viewModelScope.launch {
            combine(_searchQuery.debounce(300), _selectedFilter) { query, filter ->
                Pair(query, filter)
            }.flatMapLatest { (query, filter) ->
                when {
                    query.isNotBlank() -> vaultRepository.searchItems(query)
                    filter == VaultFilter.FAVORITES -> vaultRepository.getFavoriteItems()
                    filter == VaultFilter.PASSWORDS -> vaultRepository.getItemsByType(VaultItemType.PASSWORD)
                    filter == VaultFilter.NOTES -> vaultRepository.getItemsByType(VaultItemType.NOTE)
                    filter == VaultFilter.FILES -> vaultRepository.getItemsByType(VaultItemType.FILE)
                    else -> vaultRepository.getAllItems()
                }
            }.collect { items ->
                _uiState.update { it.copy(items = items) }
            }
        }
    }

    private fun observeConflicts() {
        viewModelScope.launch {
            vaultRepository.getConflictItems().collect { conflicts ->
                _uiState.update { it.copy(conflictItems = conflicts) }
            }
        }
    }

    fun setFilter(filter: VaultFilter) {
        _selectedFilter.value = filter
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        _uiState.update { it.copy(searchQuery = query) }
    }

    // ─── Password Items ───────────────────────────────────────────────

    fun createPassword(
        title: String,
        category: String,
        tags: List<String>,
        username: String,
        password: String,
        url: String?,
        notes: String?
    ) {
        viewModelScope.launch {
            val strength = cryptoManager.evaluatePasswordStrength(password)
            val passwordItem = PasswordItem(
                username = username,
                password = password,
                url = url,
                notes = notes,
                passwordStrength = strength
            )
            val item = vaultRepository.createPasswordItem(title, category, tags, passwordItem)
            logManager.log(LogAction.ITEM_CREATED, item.id, title)
        }
    }

    fun createNote(
        title: String,
        category: String,
        tags: List<String>,
        content: String,
        isMarkdown: Boolean = false
    ) {
        viewModelScope.launch {
            val noteItem = NoteItem(content = content, isMarkdown = isMarkdown)
            val item = vaultRepository.createNoteItem(title, category, tags, noteItem)
            logManager.log(LogAction.ITEM_CREATED, item.id, title)
        }
    }

    fun createFile(
        title: String,
        category: String,
        tags: List<String>,
        fileName: String,
        fileSize: Long,
        mimeType: String,
        localPath: String?
    ) {
        viewModelScope.launch {
            val fileItem = FileItem(fileName, fileSize, mimeType, localPath, null)
            val item = vaultRepository.createFileItem(title, category, tags, fileItem)
            logManager.log(LogAction.ITEM_CREATED, item.id, title)
        }
    }

    fun updateItem(item: VaultItem) {
        viewModelScope.launch {
            vaultRepository.updateItem(item)
            logManager.log(LogAction.ITEM_UPDATED, item.id, item.title)
        }
    }

    fun deleteItem(item: VaultItem) {
        viewModelScope.launch {
            vaultRepository.deleteItem(item.id)
            logManager.log(LogAction.ITEM_DELETED, item.id, item.title)
        }
    }

    fun toggleFavorite(item: VaultItem) {
        viewModelScope.launch {
            vaultRepository.toggleFavorite(item.id)
        }
    }

    fun decryptPassword(item: VaultItem): PasswordItem? =
        vaultRepository.decryptPasswordItem(item)

    fun decryptNote(item: VaultItem): NoteItem? =
        vaultRepository.decryptNoteItem(item)

    fun decryptFile(item: VaultItem): FileItem? =
        vaultRepository.decryptFileItem(item)

    // ─── Sync ─────────────────────────────────────────────────────────

    fun syncNow() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true) }
            logManager.log(LogAction.SYNC_STARTED)
            val result = vaultRepository.syncWithServer()
            result.onSuccess { syncResult ->
                logManager.log(LogAction.SYNC_COMPLETED)
                _uiState.update { it.copy(isSyncing = false, syncResult = syncResult) }
            }.onFailure { e ->
                logManager.log(LogAction.SYNC_FAILED)
                _uiState.update { it.copy(isSyncing = false, errorMessage = e.message) }
            }
        }
    }

    fun resolveConflict(itemId: String, useLocal: Boolean) {
        viewModelScope.launch {
            vaultRepository.resolveConflict(itemId, useLocal)
        }
    }

    // ─── Security Dashboard ───────────────────────────────────────────

    fun loadSecurityDashboard() {
        viewModelScope.launch {
            val dashboard = vaultRepository.getSecurityDashboard()
            _uiState.update { it.copy(securityDashboard = dashboard) }
        }
    }

    // ─── Password Generator ───────────────────────────────────────────

    fun generatePassword(
        length: Int = 16,
        includeLower: Boolean = true,
        includeUpper: Boolean = true,
        includeDigits: Boolean = true,
        includeSpecial: Boolean = true
    ): String = cryptoManager.generateSecurePassword(length, includeLower, includeUpper, includeDigits, includeSpecial)

    fun evaluateStrength(password: String): PasswordStrength =
        cryptoManager.evaluatePasswordStrength(password)

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearSyncResult() {
        _uiState.update { it.copy(syncResult = null) }
    }
}
