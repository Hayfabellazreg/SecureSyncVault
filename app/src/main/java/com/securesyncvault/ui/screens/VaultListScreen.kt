package com.securesyncvault.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import com.securesyncvault.domain.model.*
import com.securesyncvault.ui.components.*
import com.securesyncvault.ui.theme.VaultColors
import com.securesyncvault.viewmodel.*

// ─── Bottom Nav Items ─────────────────────────────────────────────────────────

private enum class BottomNavItem(
    val label: String,
    val selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector
) {
    VAULT("Vault", Icons.Filled.Shield, Icons.Outlined.Shield),
    FAVORITES("Favoris", Icons.Filled.Star, Icons.Outlined.StarBorder),
    SECURITY("Sécurité", Icons.Filled.Security, Icons.Outlined.Security),
    SETTINGS("Réglages", Icons.Filled.Settings, Icons.Outlined.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultListScreen(
    onNavigateToAdd: (String) -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToDashboard: () -> Unit,
    onNavigateToLogs: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToGenerator: () -> Unit,
    onNavigateToConflicts: () -> Unit,
    onNavigateToSearch: () -> Unit = {},
    authViewModel: AuthViewModel,
    viewModel: VaultViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedNavItem by remember { mutableStateOf(BottomNavItem.VAULT) }
    var showAddMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            VaultTopAppBar(
                selectedNavItem = selectedNavItem,
                isSyncing = uiState.isSyncing,
                conflictCount = uiState.conflictItems.size,
                onSync = { viewModel.syncNow() },
                onSearch = onNavigateToSearch,
                onNavigateToLogs = onNavigateToLogs,
                onNavigateToConflicts = onNavigateToConflicts,
                onLogout = { authViewModel.logout() }
            )
        },
        bottomBar = {
            VaultBottomNavBar(
                selected = selectedNavItem,
                onSelect = { item ->
                    selectedNavItem = item
                    if (item == BottomNavItem.SECURITY) {
                        viewModel.loadSecurityDashboard()
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedNavItem == BottomNavItem.VAULT) {
                Box {
                    ExtendedFloatingActionButton(
                        onClick = { showAddMenu = true },
                        containerColor = VaultColors.Primary,
                        contentColor = Color(0xFF003828),
                        icon = { Icon(Icons.Filled.Add, null) },
                        text = { Text("Ajouter", fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.shadow(
                            elevation = 8.dp,
                            shape = RoundedCornerShape(16.dp),
                            ambientColor = VaultColors.Primary.copy(alpha = 0.3f),
                            spotColor = VaultColors.Primary.copy(alpha = 0.3f)
                        )
                    )
                    DropdownMenu(
                        expanded = showAddMenu,
                        onDismissRequest = { showAddMenu = false }
                    ) {
                        AddMenuOption(
                            icon = Icons.Outlined.Lock,
                            label = "Mot de passe",
                            color = VaultColors.Primary
                        ) { showAddMenu = false; onNavigateToAdd("PASSWORD") }
                        AddMenuOption(
                            icon = Icons.Outlined.Description,
                            label = "Note sécurisée",
                            color = VaultColors.Secondary
                        ) { showAddMenu = false; onNavigateToAdd("NOTE") }
                        AddMenuOption(
                            icon = Icons.Outlined.AttachFile,
                            label = "Fichier chiffré",
                            color = VaultColors.Warning
                        ) { showAddMenu = false; onNavigateToAdd("FILE") }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AnimatedContent(
                targetState = selectedNavItem,
                transitionSpec = {
                    fadeIn(tween(200)) togetherWith fadeOut(tween(200))
                },
                label = "nav_content"
            ) { navItem ->
                when (navItem) {
                    BottomNavItem.VAULT -> VaultTab(
                        uiState = uiState,
                        viewModel = viewModel,
                        onNavigateToDetail = onNavigateToDetail,
                        onNavigateToGenerator = onNavigateToGenerator,
                        showDeleteDialog = showDeleteDialog,
                        onShowDelete = { showDeleteDialog = it },
                        onDismissDelete = { showDeleteDialog = null }
                    )
                    BottomNavItem.FAVORITES -> FavoritesTab(
                        uiState = uiState,
                        viewModel = viewModel,
                        onNavigateToDetail = onNavigateToDetail
                    )
                    BottomNavItem.SECURITY -> SecurityTab(
                        uiState = uiState,
                        onNavigateToDashboard = onNavigateToDashboard
                    )
                    BottomNavItem.SETTINGS -> SettingsQuickTab(
                        onNavigateToSettings = onNavigateToSettings,
                        onLogout = { authViewModel.logout() }
                    )
                }
            }
        }
    }
}

// ─── Top App Bar ──────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VaultTopAppBar(
    selectedNavItem: BottomNavItem,
    isSyncing: Boolean,
    conflictCount: Int,
    onSync: () -> Unit,
    onSearch: () -> Unit,
    onNavigateToLogs: () -> Unit,
    onNavigateToConflicts: () -> Unit,
    onLogout: () -> Unit
) {
    val syncRotation by rememberInfiniteTransition(label = "sync").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing)),
        label = "rotation"
    )
    var showMenu by remember { mutableStateOf(false) }

    TopAppBar(
        title = {
            Column {
                Text(
                    when (selectedNavItem) {
                        BottomNavItem.VAULT -> "Mon Vault"
                        BottomNavItem.FAVORITES -> "Favoris"
                        BottomNavItem.SECURITY -> "Sécurité"
                        BottomNavItem.SETTINGS -> "Réglages"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        actions = {
            IconButton(onClick = onSearch) {
                Icon(
                    Icons.Outlined.Search,
                    "Rechercher",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onSync) {
                Icon(
                    imageVector = Icons.Outlined.CloudSync,
                    contentDescription = "Sync",
                    tint = if (isSyncing) VaultColors.Primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = if (isSyncing) Modifier.rotate(syncRotation) else Modifier
                )
            }
            if (conflictCount > 0) {
                BadgedBox(
                    badge = {
                        Badge(containerColor = VaultColors.Warning) {
                            Text("$conflictCount")
                        }
                    }
                ) {
                    IconButton(onClick = onNavigateToConflicts) {
                        Icon(
                            Icons.Outlined.Warning,
                            "Conflits",
                            tint = VaultColors.Warning
                        )
                    }
                }
            }
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Filled.MoreVert, "Plus")
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Historique") },
                        onClick = { showMenu = false; onNavigateToLogs() },
                        leadingIcon = { Icon(Icons.Outlined.History, null) }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Déconnexion", color = MaterialTheme.colorScheme.error) },
                        onClick = { showMenu = false; onLogout() },
                        leadingIcon = {
                            Icon(Icons.Outlined.Logout, null, tint = MaterialTheme.colorScheme.error)
                        }
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
        )
    )
}

// ─── Bottom Navigation Bar ────────────────────────────────────────────────────

@Composable
private fun VaultBottomNavBar(
    selected: BottomNavItem,
    onSelect: (BottomNavItem) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp
    ) {
        BottomNavItem.values().forEach { item ->
            val isSelected = selected == item
            NavigationBarItem(
                selected = isSelected,
                onClick = { onSelect(item) },
                icon = {
                    Icon(
                        imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label
                    )
                },
                label = {
                    Text(
                        item.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = VaultColors.Primary,
                    selectedTextColor = VaultColors.Primary,
                    indicatorColor = VaultColors.Primary.copy(alpha = 0.12f)
                )
            )
        }
    }
}

// ─── Vault Tab ────────────────────────────────────────────────────────────────

@Composable
private fun VaultTab(
    uiState: VaultUiState,
    viewModel: VaultViewModel,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToGenerator: () -> Unit,
    showDeleteDialog: String?,
    onShowDelete: (String) -> Unit,
    onDismissDelete: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                QuickActionChip(
                    icon = Icons.Outlined.AutoAwesome,
                    label = "Générateur",
                    onClick = onNavigateToGenerator,
                    color = VaultColors.Primary
                )
            }
            item {
                FilterChip(
                    selected = uiState.selectedFilter == VaultFilter.ALL,
                    onClick = { viewModel.setFilter(VaultFilter.ALL) },
                    label = { Text("Tous (${uiState.items.size})") }
                )
            }
            item {
                FilterChip(
                    selected = uiState.selectedFilter == VaultFilter.PASSWORDS,
                    onClick = { viewModel.setFilter(VaultFilter.PASSWORDS) },
                    label = { Text("Mots de passe") },
                    leadingIcon = {
                        Icon(Icons.Outlined.Lock, null, modifier = Modifier.size(14.dp))
                    }
                )
            }
            item {
                FilterChip(
                    selected = uiState.selectedFilter == VaultFilter.NOTES,
                    onClick = { viewModel.setFilter(VaultFilter.NOTES) },
                    label = { Text("Notes") },
                    leadingIcon = {
                        Icon(Icons.Outlined.Description, null, modifier = Modifier.size(14.dp))
                    }
                )
            }
            item {
                FilterChip(
                    selected = uiState.selectedFilter == VaultFilter.FILES,
                    onClick = { viewModel.setFilter(VaultFilter.FILES) },
                    label = { Text("Fichiers") },
                    leadingIcon = {
                        Icon(Icons.Outlined.AttachFile, null, modifier = Modifier.size(14.dp))
                    }
                )
            }
        }

        // Sync banner
        SyncStatusBanner(
            isSyncing = uiState.isSyncing,
            lastSyncText = null,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
        )

        // Items
        if (uiState.items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyVaultState(
                    filter = uiState.selectedFilter
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(uiState.items, key = { it.id }) { item ->
                    VaultItemCard(
                        item = item,
                        onClick = { onNavigateToDetail(item.id) },
                        onFavoriteToggle = { viewModel.toggleFavorite(item) },
                        onDelete = { onShowDelete(item.id) }
                    )
                }
                item { Spacer(Modifier.height(90.dp)) }
            }
        }
    }

    // Delete dialog
    showDeleteDialog?.let { itemId ->
        AlertDialog(
            onDismissRequest = onDismissDelete,
            icon = { Icon(Icons.Outlined.DeleteForever, null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Supprimer l'élément ?") },
            text = {
                Text("Cet élément sera supprimé de votre vault et marqué pour suppression lors de la prochaine synchronisation.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        uiState.items.find { it.id == itemId }?.let { viewModel.deleteItem(it) }
                        onDismissDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Supprimer") }
            },
            dismissButton = {
                TextButton(onClick = onDismissDelete) { Text("Annuler") }
            }
        )
    }
}

// ─── Favorites Tab ────────────────────────────────────────────────────────────

@Composable
private fun FavoritesTab(
    uiState: VaultUiState,
    viewModel: VaultViewModel,
    onNavigateToDetail: (String) -> Unit
) {
    val favorites = remember(uiState.items) { uiState.items.filter { it.isFavorite } }

    if (favorites.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyState(
                icon = {
                    Icon(
                        Icons.Outlined.StarBorder,
                        null,
                        tint = Color(0xFFFFB347).copy(alpha = 0.5f),
                        modifier = Modifier.size(64.dp)
                    )
                },
                title = "Aucun favori",
                subtitle = "Marquez des éléments comme favoris depuis la liste du vault"
            )
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Surface(
                color = Color(0xFFFFB347).copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Star,
                        null,
                        tint = Color(0xFFFFB347),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        "${favorites.size} favori(s)",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFFFB347),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(favorites, key = { it.id }) { item ->
                    VaultItemCard(
                        item = item,
                        onClick = { onNavigateToDetail(item.id) },
                        onFavoriteToggle = { viewModel.toggleFavorite(item) },
                        onDelete = {}
                    )
                }
                item { Spacer(Modifier.height(90.dp)) }
            }
        }
    }
}

// ─── Security Tab (inline dashboard) ─────────────────────────────────────────

@Composable
private fun SecurityTab(
    uiState: VaultUiState,
    onNavigateToDashboard: () -> Unit
) {
    val dashboard = uiState.securityDashboard

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (dashboard == null) {
            Box(
                modifier = Modifier.fillMaxWidth().height(200.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = VaultColors.Primary)
            }
        } else {
            // Score card
            ScoreCard(score = dashboard.overallScore, onClick = onNavigateToDashboard)

            // Stats row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniStatCard(
                    label = "Total",
                    value = "${dashboard.totalItems}",
                    color = VaultColors.Primary,
                    modifier = Modifier.weight(1f)
                )
                MiniStatCard(
                    label = "Faibles",
                    value = "${dashboard.weakPasswords}",
                    color = if (dashboard.weakPasswords > 0) VaultColors.Warning else VaultColors.Success,
                    modifier = Modifier.weight(1f)
                )
                MiniStatCard(
                    label = "Réutilisés",
                    value = "${dashboard.reusedPasswords}",
                    color = if (dashboard.reusedPasswords > 0) VaultColors.Error else VaultColors.Success,
                    modifier = Modifier.weight(1f)
                )
            }

            // Recommendations
            SectionHeader("Recommandations")
            dashboard.recommendations.forEach { rec ->
                RecommendationCard(text = rec)
            }

            OutlinedButton(
                onClick = onNavigateToDashboard,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Outlined.OpenInNew, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Voir le tableau de bord complet")
            }
        }
        Spacer(Modifier.height(60.dp))
    }
}

@Composable
private fun ScoreCard(score: Int, onClick: () -> Unit) {
    val scoreColor = when {
        score >= 80 -> VaultColors.Success
        score >= 50 -> VaultColors.Warning
        else -> VaultColors.Error
    }
    val scoreLabel = when {
        score >= 80 -> "Excellent"
        score >= 50 -> "À améliorer"
        else -> "Risqué"
    }

    Surface(
        color = scoreColor.copy(alpha = 0.08f),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(scoreColor.copy(alpha = 0.15f))
                    .border(2.dp, scoreColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "$score",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = scoreColor
                )
            }
            Column {
                Text(
                    "Score de sécurité",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    scoreLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scoreColor,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { score / 100f },
                    modifier = Modifier.fillMaxWidth(0.6f).height(4.dp).clip(RoundedCornerShape(2.dp)),
                    color = scoreColor,
                    trackColor = scoreColor.copy(alpha = 0.2f)
                )
            }
        }
    }
}

@Composable
private fun MiniStatCard(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun RecommendationCard(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Outlined.TipsAndUpdates,
                null,
                tint = VaultColors.Warning,
                modifier = Modifier.size(18.dp)
            )
            Text(text, style = MaterialTheme.typography.bodySmall)
        }
    }
}

// ─── Settings Quick Tab ───────────────────────────────────────────────────────

@Composable
private fun SettingsQuickTab(
    onNavigateToSettings: () -> Unit,
    onLogout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = VaultColors.Primary.copy(alpha = 0.08f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(VaultColors.Primary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Person, null, tint = VaultColors.Primary, modifier = Modifier.size(24.dp))
                }
                Column {
                    Text("Mon compte", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Gérer votre profil", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Button(
            onClick = onNavigateToSettings,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface)
        ) {
            Icon(Icons.Outlined.Settings, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Paramètres complets")
        }

        OutlinedButton(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
        ) {
            Icon(Icons.Outlined.Logout, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Déconnexion", fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(60.dp))
    }
}

// ─── Helpers ──────────────────────────────────────────────────────────────────

@Composable
private fun AddMenuOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = { Text(label) },
        onClick = onClick,
        leadingIcon = { Icon(icon, null, tint = color) }
    )
}

@Composable
private fun QuickActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    AssistChip(
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        leadingIcon = {
            Icon(icon, null, modifier = Modifier.size(16.dp), tint = color)
        },
        colors = AssistChipDefaults.assistChipColors(
            leadingIconContentColor = color,
            containerColor = color.copy(alpha = 0.1f)
        ),
        border = AssistChipDefaults.assistChipBorder(
            enabled = true,
            borderColor = color.copy(alpha = 0.3f)
        )
    )
}

@Composable
private fun EmptyVaultState(filter: VaultFilter) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(32.dp)
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(VaultColors.Primary.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.Lock,
                null,
                tint = VaultColors.Primary.copy(alpha = 0.5f),
                modifier = Modifier.size(40.dp)
            )
        }
        Text(
            if (filter == VaultFilter.ALL) "Vault vide" else "Aucun élément",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            if (filter == VaultFilter.ALL)
                "Ajoutez votre premier élément avec le bouton +"
            else
                "Aucun élément dans cette catégorie",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}
