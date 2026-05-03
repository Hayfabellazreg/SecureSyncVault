package com.securesyncvault.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.securesyncvault.ui.components.*
import com.securesyncvault.ui.theme.VaultColors
import com.securesyncvault.viewmodel.VaultViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditItemScreen(
    itemType: String?,
    itemId: String?,
    onNavigateBack: () -> Unit,
    viewModel: VaultViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val isEdit = itemId != null
    val type = itemType ?: "PASSWORD"

    // ─── Common fields ─────────────────────────────────────────────────
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var tagsText by remember { mutableStateOf("") }

    // ─── Password fields ────────────────────────────────────────────────
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    // ─── Note fields ────────────────────────────────────────────────────
    var noteContent by remember { mutableStateOf("") }
    var isMarkdown by remember { mutableStateOf(false) }

    // ─── File fields ─────────────────────────────────────────────────────
    var selectedFileUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by remember { mutableStateOf("") }
    var selectedFileSize by remember { mutableStateOf(0L) }
    var selectedMimeType by remember { mutableStateOf("") }

    val fileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            selectedFileUri = it
            val cursor = context.contentResolver.query(it, null, null, null, null)
            cursor?.use { c ->
                val nameIdx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                val sizeIdx = c.getColumnIndex(android.provider.OpenableColumns.SIZE)
                c.moveToFirst()
                selectedFileName = if (nameIdx >= 0) c.getString(nameIdx) else "unknown"
                selectedFileSize = if (sizeIdx >= 0) c.getLong(sizeIdx) else 0L
            }
            selectedMimeType = context.contentResolver.getType(it) ?: "application/octet-stream"
        }
    }

    val passwordStrength = remember(password) {
        if (password.isNotBlank()) viewModel.evaluateStrength(password) else null
    }

    // Pre-fill when editing
    LaunchedEffect(itemId) {
        if (itemId != null) {
            val item = uiState.items.find { it.id == itemId } ?: return@LaunchedEffect
            title = item.title
            category = item.category
            tagsText = item.tags.joinToString(", ")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEdit) "Edit Item" else when (type) {
                            "PASSWORD" -> "Add Password"
                            "NOTE" -> "Add Secure Note"
                            "FILE" -> "Add File"
                            else -> "Add Item"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "Back")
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Type badge
            Surface(
                color = when (type) {
                    "PASSWORD" -> VaultColors.Primary.copy(alpha = 0.1f)
                    "NOTE" -> VaultColors.Secondary.copy(alpha = 0.1f)
                    else -> VaultColors.Warning.copy(alpha = 0.1f)
                },
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when (type) {
                            "PASSWORD" -> Icons.Outlined.Lock
                            "NOTE" -> Icons.Outlined.Description
                            else -> Icons.Outlined.AttachFile
                        },
                        contentDescription = null,
                        tint = when (type) {
                            "PASSWORD" -> VaultColors.Primary
                            "NOTE" -> VaultColors.Secondary
                            else -> VaultColors.Warning
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = when (type) { "PASSWORD" -> "Password"; "NOTE" -> "Secure Note"; else -> "File" },
                        style = MaterialTheme.typography.labelMedium,
                        color = when (type) {
                            "PASSWORD" -> VaultColors.Primary
                            "NOTE" -> VaultColors.Secondary
                            else -> VaultColors.Warning
                        }
                    )
                }
            }

            SectionHeader("General")
            SecureTextField(
                value = title,
                onValueChange = { title = it },
                label = "Title *",
                modifier = Modifier.fillMaxWidth()
            )
            SecureTextField(
                value = category,
                onValueChange = { category = it },
                label = "Category",
                modifier = Modifier.fillMaxWidth()
            )
            SecureTextField(
                value = tagsText,
                onValueChange = { tagsText = it },
                label = "Tags (comma separated)",
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 4.dp))

            when (type) {
                "PASSWORD" -> PasswordFields(
                    username = username, onUsernameChange = { username = it },
                    password = password, onPasswordChange = { password = it },
                    url = url, onUrlChange = { url = it },
                    notes = notes, onNotesChange = { notes = it },
                    passwordStrength = passwordStrength,
                    onGenerate = { password = viewModel.generatePassword() }
                )
                "NOTE" -> NoteFields(
                    content = noteContent, onContentChange = { noteContent = it },
                    isMarkdown = isMarkdown, onMarkdownChange = { isMarkdown = it }
                )
                "FILE" -> FileFields(
                    selectedFileName = selectedFileName,
                    selectedFileSize = selectedFileSize,
                    onPickFile = { fileLauncher.launch(arrayOf("*/*")) }
                )
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    val tags = tagsText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    when (type) {
                        "PASSWORD" -> viewModel.createPassword(
                            title, category, tags, username, password,
                            url.ifBlank { null }, notes.ifBlank { null }
                        )
                        "NOTE" -> viewModel.createNote(title, category, tags, noteContent, isMarkdown)
                        "FILE" -> viewModel.createFile(
                            title, category, tags,
                            selectedFileName, selectedFileSize,
                            selectedMimeType, selectedFileUri?.toString()
                        )
                    }
                    onNavigateBack()
                },
                enabled = title.isNotBlank() && when (type) {
                    "PASSWORD" -> password.isNotBlank()
                    "NOTE" -> noteContent.isNotBlank()
                    "FILE" -> selectedFileName.isNotBlank()
                    else -> true
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Outlined.Save, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (isEdit) "Update Item" else "Save Item",
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

// ─── Section composables ──────────────────────────────────────────────────────

@Composable
private fun PasswordFields(
    username: String, onUsernameChange: (String) -> Unit,
    password: String, onPasswordChange: (String) -> Unit,
    url: String, onUrlChange: (String) -> Unit,
    notes: String, onNotesChange: (String) -> Unit,
    passwordStrength: com.securesyncvault.domain.model.PasswordStrength?,
    onGenerate: () -> Unit
) {
    SectionHeader("Credentials")
    SecureTextField(
        value = username, onValueChange = onUsernameChange,
        label = "Username / Email", modifier = Modifier.fillMaxWidth()
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SecureTextField(
            value = password, onValueChange = onPasswordChange,
            label = "Password", isPassword = true,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onGenerate) {
            Icon(Icons.Outlined.AutoAwesome, "Generate", tint = VaultColors.Primary)
        }
    }
    passwordStrength?.let {
        PasswordStrengthBar(strength = it, modifier = Modifier.fillMaxWidth())
    }
    SectionHeader("Details")
    SecureTextField(
        value = url, onValueChange = onUrlChange,
        label = "Website URL", modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = notes, onValueChange = onNotesChange,
        label = { Text("Notes") },
        modifier = Modifier.fillMaxWidth().height(100.dp),
        shape = RoundedCornerShape(12.dp), maxLines = 4
    )
}

@Composable
private fun NoteFields(
    content: String, onContentChange: (String) -> Unit,
    isMarkdown: Boolean, onMarkdownChange: (Boolean) -> Unit
) {
    SectionHeader("Content")
    OutlinedTextField(
        value = content, onValueChange = onContentChange,
        label = { Text("Note content") },
        modifier = Modifier.fillMaxWidth().height(200.dp),
        shape = RoundedCornerShape(12.dp), maxLines = 10
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Switch(checked = isMarkdown, onCheckedChange = onMarkdownChange)
        Spacer(Modifier.width(8.dp))
        Text("Markdown format", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun FileFields(
    selectedFileName: String,
    selectedFileSize: Long,
    onPickFile: () -> Unit
) {
    SectionHeader("File")
    if (selectedFileName.isNotBlank()) {
        Surface(
            color = VaultColors.Primary.copy(alpha = 0.08f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Outlined.InsertDriveFile, null,
                    tint = VaultColors.Warning, modifier = Modifier.size(32.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        selectedFileName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        formatFileSize(selectedFileSize),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onPickFile) {
                    Icon(Icons.Outlined.Edit, "Change file", modifier = Modifier.size(18.dp))
                }
            }
        }
    } else {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Outlined.CloudUpload, null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    "No file selected",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "File will be encrypted and stored in your vault",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onPickFile,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Outlined.FolderOpen, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Browse Files")
                }
            }
        }
    }
}

private fun formatFileSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    bytes < 1024 * 1024 * 1024 -> "${"%.1f".format(bytes / (1024f * 1024f))} MB"
    else -> "${"%.1f".format(bytes / (1024f * 1024f * 1024f))} GB"
}
