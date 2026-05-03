package com.securesyncvault.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.securesyncvault.ui.components.SectionHeader
import com.securesyncvault.ui.theme.VaultColors
import com.securesyncvault.viewmodel.ExportImportAction
import com.securesyncvault.viewmodel.ExportImportViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportImportScreen(
    onNavigateBack: () -> Unit,
    viewModel: ExportImportViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    // ─── File pickers ────────────────────────────────────────────────────
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        uri?.let { viewModel.prepareAction(ExportImportAction.Export(it)) }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { viewModel.prepareAction(ExportImportAction.Import(it)) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Export / Import", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Outlined.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ─── Warning banner ───────────────────────────────────────────
            Surface(
                color = VaultColors.Warning.copy(alpha = 0.1f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Outlined.Warning, null,
                        tint = VaultColors.Warning,
                        modifier = Modifier.size(20.dp).padding(top = 2.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Keep your backup passphrase safe",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = VaultColors.Warning
                        )
                        Text(
                            "The export file is encrypted with your passphrase. Without it, the data cannot be recovered.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // ─── Success/Error toasts ─────────────────────────────────────
            uiState.exportSuccess?.let { count ->
                ResultBanner(
                    icon = Icons.Outlined.CloudDone,
                    message = "Exported $count items successfully",
                    isSuccess = true,
                    onDismiss = { viewModel.clearMessages() }
                )
            }
            uiState.importSuccess?.let { stats ->
                ResultBanner(
                    icon = Icons.Outlined.CloudDone,
                    message = "Import complete: ${stats.inserted} added, ${stats.updated} updated, ${stats.skipped} skipped",
                    isSuccess = true,
                    onDismiss = { viewModel.clearMessages() }
                )
            }
            uiState.errorMessage?.let { msg ->
                ResultBanner(
                    icon = Icons.Outlined.Error,
                    message = msg,
                    isSuccess = false,
                    onDismiss = { viewModel.clearMessages() }
                )
            }

            // ─── Export ───────────────────────────────────────────────────
            SectionHeader("Export")
            ExportImportCard(
                icon = Icons.Outlined.FileDownload,
                title = "Export vault",
                subtitle = "Save an encrypted backup of all your items",
                iconTint = VaultColors.Primary,
                isLoading = uiState.isLoading && uiState.pendingAction is ExportImportAction.Export,
                onClick = {
                    val ts = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
                    exportLauncher.launch("securevault_backup_$ts.enc")
                }
            )

            // ─── Import ───────────────────────────────────────────────────
            SectionHeader("Import")
            ExportImportCard(
                icon = Icons.Outlined.FileUpload,
                title = "Import vault",
                subtitle = "Restore items from an encrypted backup file",
                iconTint = VaultColors.Secondary,
                isLoading = uiState.isLoading && uiState.pendingAction is ExportImportAction.Import,
                onClick = {
                    importLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                }
            )

            // ─── Info card ────────────────────────────────────────────────
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "About backups",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    InfoRow("Format", "Encrypted binary (.enc)")
                    InfoRow("Encryption", "AES-256-GCM")
                    InfoRow("Conflicts", "Existing items are not overwritten")
                    InfoRow("Passphrase", "Required to export and import")
                }
            }
        }
    }

    // ─── Passphrase dialog ────────────────────────────────────────────────
    if (uiState.showPassphraseDialog) {
        PassphraseDialog(
            isExport = uiState.pendingAction is ExportImportAction.Export,
            onConfirm = { passphrase -> viewModel.executeWithPassphrase(passphrase) },
            onDismiss = { viewModel.dismissDialog() }
        )
    }
}

// ─── Sub-components ───────────────────────────────────────────────────────────

@Composable
private fun ExportImportCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color,
    isLoading: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isLoading, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconTint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = iconTint
                    )
                } else {
                    Icon(icon, null, tint = iconTint, modifier = Modifier.size(24.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.Outlined.ChevronRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ResultBanner(
    icon: ImageVector,
    message: String,
    isSuccess: Boolean,
    onDismiss: () -> Unit
) {
    val color = if (isSuccess) VaultColors.Success else VaultColors.Error
    Surface(
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Outlined.Close, null, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PassphraseDialog(
    isExport: Boolean,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var passphrase by remember { mutableStateOf("") }
    var passphraseConfirm by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    val mismatch = isExport && passphraseConfirm.isNotBlank() && passphrase != passphraseConfirm

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                if (isExport) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                null,
                tint = VaultColors.Primary
            )
        },
        title = {
            Text(if (isExport) "Set backup passphrase" else "Enter backup passphrase")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    if (isExport)
                        "Choose a strong passphrase to protect your backup. You will need it to restore."
                    else
                        "Enter the passphrase you used when creating this backup.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("Passphrase") },
                    singleLine = true,
                    visualTransformation = if (visible) VisualTransformation.None
                                          else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = null
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (isExport) {
                    OutlinedTextField(
                        value = passphraseConfirm,
                        onValueChange = { passphraseConfirm = it },
                        label = { Text("Confirm passphrase") },
                        singleLine = true,
                        isError = mismatch,
                        visualTransformation = if (visible) VisualTransformation.None
                                              else PasswordVisualTransformation(),
                        supportingText = if (mismatch) {
                            { Text("Passphrases do not match") }
                        } else null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(passphrase) },
                enabled = passphrase.length >= 8 && !mismatch,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (isExport) "Export" else "Import")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
