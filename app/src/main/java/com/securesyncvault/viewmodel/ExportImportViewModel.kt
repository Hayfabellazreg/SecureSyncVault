package com.securesyncvault.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.securesyncvault.domain.model.LogAction
import com.securesyncvault.logs.ActivityLogManager
import com.securesyncvault.utils.ExportImportManager
import com.securesyncvault.utils.ImportStats
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ExportImportUiState(
    val isLoading: Boolean = false,
    val exportSuccess: Int? = null,       // number of exported items
    val importSuccess: ImportStats? = null,
    val errorMessage: String? = null,
    val showPassphraseDialog: Boolean = false,
    val pendingAction: ExportImportAction? = null
)

sealed class ExportImportAction {
    data class Export(val uri: Uri) : ExportImportAction()
    data class Import(val uri: Uri) : ExportImportAction()
}

@HiltViewModel
class ExportImportViewModel @Inject constructor(
    private val exportImportManager: ExportImportManager,
    private val logManager: ActivityLogManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExportImportUiState())
    val uiState: StateFlow<ExportImportUiState> = _uiState.asStateFlow()

    // Called when user picks a URI (export destination or import source)
    fun prepareAction(action: ExportImportAction) {
        _uiState.update { it.copy(pendingAction = action, showPassphraseDialog = true) }
    }

    // Called when user confirms passphrase in dialog
    fun executeWithPassphrase(passphrase: String) {
        val action = _uiState.value.pendingAction ?: return
        _uiState.update { it.copy(showPassphraseDialog = false, isLoading = true) }

        viewModelScope.launch {
            when (action) {
                is ExportImportAction.Export -> {
                    val result = exportImportManager.exportToUri(action.uri, passphrase)
                    result.onSuccess { count ->
                        logManager.log(LogAction.EXPORT_DATA)
                        _uiState.update { it.copy(isLoading = false, exportSuccess = count, pendingAction = null) }
                    }.onFailure { e ->
                        _uiState.update { it.copy(isLoading = false, errorMessage = e.message ?: "Export failed", pendingAction = null) }
                    }
                }
                is ExportImportAction.Import -> {
                    val result = exportImportManager.importFromUri(action.uri, passphrase)
                    result.onSuccess { stats ->
                        logManager.log(LogAction.IMPORT_DATA)
                        _uiState.update { it.copy(isLoading = false, importSuccess = stats, pendingAction = null) }
                    }.onFailure { e ->
                        _uiState.update { it.copy(isLoading = false, errorMessage = "Import failed — wrong passphrase or invalid file", pendingAction = null) }
                    }
                }
            }
        }
    }

    fun dismissDialog() {
        _uiState.update { it.copy(showPassphraseDialog = false, pendingAction = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(exportSuccess = null, importSuccess = null, errorMessage = null) }
    }
}
