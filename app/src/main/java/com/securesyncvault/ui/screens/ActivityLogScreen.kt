package com.securesyncvault.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.securesyncvault.domain.model.ActivityLog
import com.securesyncvault.domain.model.LogAction
import com.securesyncvault.ui.components.toDisplayString
import com.securesyncvault.ui.theme.VaultColors
import com.securesyncvault.viewmodel.VaultViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityLogScreen(
    onNavigateBack: () -> Unit,
    viewModel: VaultViewModel = hiltViewModel()
) {
    val logs by viewModel.activityLogs.collectAsState(initial = emptyList())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Activité du Vault", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, "Retour") }
                }
            )
        }
    ) { padding ->
        if (logs.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Outlined.History,
                        null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                    Text(
                        "Aucune activité récente",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(logs, key = { it.id }) { log ->
                    LogItemCard(log)
                }
            }
        }
    }
}

@Composable
fun LogItemCard(log: ActivityLog) {
    val actionColor = when (log.action) {
        LogAction.ITEM_CREATED  -> VaultColors.Success
        LogAction.ITEM_DELETED  -> VaultColors.Error
        LogAction.SYNC_FAILED   -> VaultColors.Error
        LogAction.LOGOUT        -> VaultColors.Warning
        LogAction.EXPORT_DATA   -> VaultColors.Warning
        else                    -> VaultColors.Primary
    }
    val actionIcon = when (log.action) {
        LogAction.LOGIN, LogAction.BIOMETRIC_AUTH -> Icons.Outlined.Login
        LogAction.LOGOUT                          -> Icons.Outlined.Logout
        LogAction.ITEM_CREATED                    -> Icons.Outlined.AddCircle
        LogAction.ITEM_UPDATED                    -> Icons.Outlined.Edit
        LogAction.ITEM_DELETED                    -> Icons.Outlined.Delete
        LogAction.ITEM_VIEWED                     -> Icons.Outlined.Visibility
        LogAction.SYNC_STARTED,
        LogAction.SYNC_COMPLETED                  -> Icons.Outlined.CloudSync
        LogAction.SYNC_FAILED                     -> Icons.Outlined.CloudOff
        LogAction.EXPORT_DATA                     -> Icons.Outlined.FileUpload
        LogAction.IMPORT_DATA                     -> Icons.Outlined.FileDownload
        LogAction.PASSWORD_CHANGED                -> Icons.Outlined.Lock
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Icon bubble
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(actionColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    actionIcon,
                    null,
                    tint = actionColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Text
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.action.name.replace("_", " ")
                        .lowercase()
                        .replaceFirstChar { c -> c.uppercase() },
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium
                )
                if (log.itemTitle != null) {
                    Text(
                        text = log.itemTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Timestamp
            Text(
                text = log.timestamp.toDisplayString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
