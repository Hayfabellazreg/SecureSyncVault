package com.securesyncvault.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.securesyncvault.domain.model.*
import com.securesyncvault.ui.components.toDisplayString
import com.securesyncvault.ui.theme.VaultColors
import com.securesyncvault.viewmodel.VaultViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemDetailScreen(
    itemId: String,
    onNavigateBack: () -> Unit,
    onNavigateToEdit: (String) -> Unit,
    viewModel: VaultViewModel = hiltViewModel()
) {
    val item by viewModel.getItem(itemId).collectAsState(initial = null)
    val clipboardManager = LocalClipboardManager.current
    var showDeleteDialog by remember { mutableStateOf(false) }

    // Decrypt type-specific data when the item loads
    val passwordData = remember(item) {
        item?.takeIf { it.type == VaultItemType.PASSWORD }?.let { viewModel.decryptPassword(it) }
    }
    val noteData = remember(item) {
        item?.takeIf { it.type == VaultItemType.NOTE }?.let { viewModel.decryptNote(it) }
    }
    val fileData = remember(item) {
        item?.takeIf { it.type == VaultItemType.FILE }?.let { viewModel.decryptFile(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Détails", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, "Retour")
                    }
                },
                actions = {
                    IconButton(onClick = { item?.let { viewModel.toggleFavorite(it) } }) {
                        Icon(
                            imageVector = if (item?.isFavorite == true) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = "Favori",
                            tint = if (item?.isFavorite == true) Color(0xFFFFB347) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onNavigateToEdit(itemId) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Modifier")
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Supprimer",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        val currentItem = item
        if (currentItem == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = VaultColors.Primary)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Spacer(Modifier.height(4.dp))

                // ─── Header ───────────────────────────────────────────────
                val typeColor = when (currentItem.type) {
                    VaultItemType.PASSWORD -> VaultColors.Primary
                    VaultItemType.NOTE -> VaultColors.Secondary
                    VaultItemType.FILE -> VaultColors.Warning
                }
                val typeIcon = when (currentItem.type) {
                    VaultItemType.PASSWORD -> Icons.Outlined.Lock
                    VaultItemType.NOTE -> Icons.Outlined.Description
                    VaultItemType.FILE -> Icons.Outlined.AttachFile
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(typeColor.copy(alpha = 0.13f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = typeIcon,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                            tint = typeColor
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = currentItem.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = currentItem.type.name.lowercase()
                            .replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.bodyLarge,
                        color = typeColor
                    )
                    if (currentItem.category.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                currentItem.category,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // ─── Meta info ────────────────────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetaChip(
                        icon = Icons.Outlined.CalendarToday,
                        label = "Modifié",
                        value = currentItem.updatedAt.toDisplayString(),
                        modifier = Modifier.weight(1f)
                    )
                    MetaChip(
                        icon = Icons.Outlined.CloudDone,
                        label = "Sync",
                        value = currentItem.syncStatus.name.lowercase()
                            .replaceFirstChar { c -> c.uppercase() },
                        modifier = Modifier.weight(1f)
                    )
                }

                // ─── Password details ─────────────────────────────────────
                if (currentItem.type == VaultItemType.PASSWORD && passwordData != null) {
                    SectionLabel("Identifiants")
                    DetailRow(
                        label = "IDENTIFIANT",
                        value = passwordData.username,
                        icon = Icons.Outlined.Person,
                        onCopy = { clipboardManager.setText(AnnotatedString(passwordData.username)) }
                    )
                    DetailRow(
                        label = "MOT DE PASSE",
                        value = passwordData.password,
                        icon = Icons.Outlined.Lock,
                        onCopy = { clipboardManager.setText(AnnotatedString(passwordData.password)) },
                        isSensitive = true
                    )
                    if (!passwordData.url.isNullOrBlank()) {
                        val url = passwordData.url!!
                        DetailRow(
                            label = "SITE WEB",
                            value = url,
                            icon = Icons.Outlined.Language,
                            onCopy = { clipboardManager.setText(AnnotatedString(url)) }
                        )
                    }
                    if (!passwordData.notes.isNullOrBlank()) {
                        val notes = passwordData.notes!!
                        DetailRow(
                            label = "NOTES",
                            value = notes,
                            icon = Icons.Outlined.Notes
                        )
                    }
                }

                // ─── Note details ─────────────────────────────────────────
                if (currentItem.type == VaultItemType.NOTE && noteData != null) {
                    SectionLabel("Contenu de la note")
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = noteData.content,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                // ─── File details ─────────────────────────────────────────
                if (currentItem.type == VaultItemType.FILE && fileData != null) {
                    SectionLabel("Informations du fichier")
                    DetailRow(
                        label = "NOM DU FICHIER",
                        value = fileData.fileName,
                        icon = Icons.Outlined.InsertDriveFile
                    )
                    DetailRow(
                        label = "TYPE",
                        value = fileData.mimeType,
                        icon = Icons.Outlined.Category
                    )
                    DetailRow(
                        label = "TAILLE",
                        value = "${fileData.fileSize / 1024} Ko",
                        icon = Icons.Outlined.Storage
                    )
                }

                // ─── Tags ─────────────────────────────────────────────────
                if (currentItem.tags.isNotEmpty()) {
                    SectionLabel("Tags")
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        currentItem.tags.forEach { tag ->
                            Surface(
                                color = VaultColors.Primary.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    "#$tag",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VaultColors.Primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(32.dp))
            }
        }
    }

    // ─── Delete Dialog ────────────────────────────────────────────────────
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            icon = { Icon(Icons.Outlined.DeleteForever, null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Supprimer l'élément ?") },
            text = {
                Text("Cet élément sera supprimé définitivement lors de la prochaine synchronisation.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        item?.let { viewModel.deleteItem(it) }
                        showDeleteDialog = false
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Supprimer") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Annuler") }
            }
        )
    }
}

// ─── Helper composables ───────────────────────────────────────────────────────

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Bold,
        letterSpacing = androidx.compose.ui.unit.TextUnit(1.5f, androidx.compose.ui.unit.TextUnitType.Sp),
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
private fun MetaChip(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun DetailRow(
    label: String,
    value: String,
    icon: ImageVector,
    onCopy: (() -> Unit)? = null,
    isSensitive: Boolean = false,
    modifier: Modifier = Modifier
) {
    var isVisible by remember { mutableStateOf(!isSensitive) }

    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(6.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (isVisible) value else "•".repeat(12),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium
                )
                if (isSensitive) {
                    IconButton(onClick = { isVisible = !isVisible }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            if (isVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (onCopy != null) {
                    IconButton(onClick = onCopy, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Outlined.ContentCopy,
                            null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
