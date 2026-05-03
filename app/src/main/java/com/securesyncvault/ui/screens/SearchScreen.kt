package com.securesyncvault.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import com.securesyncvault.domain.model.*
import com.securesyncvault.ui.components.*
import com.securesyncvault.ui.theme.VaultColors
import com.securesyncvault.viewmodel.VaultViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    viewModel: VaultViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusRequester = remember { FocusRequester() }
    var selectedType by remember { mutableStateOf<VaultItemType?>(null) }

    val filteredItems = remember(uiState.items, selectedType, uiState.searchQuery) {
        val query = uiState.searchQuery.lowercase()
        uiState.items.filter { item ->
            val matchesQuery = item.title.lowercase().contains(query) || 
                             item.category.lowercase().contains(query) ||
                             item.tags.any { it.lowercase().contains(query) }
            val matchesType = selectedType == null || item.type == selectedType
            matchesQuery && matchesType
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = {
                            Text(
                                "Rechercher dans le vault...",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.Search,
                                null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = if (uiState.searchQuery.isNotBlank()) {
                            {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Outlined.Clear, null)
                                }
                            }
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VaultColors.Primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )
                },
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
        ) {
            // Type filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TypeFilterChip(
                    label = "Tous",
                    selected = selectedType == null,
                    onClick = { selectedType = null },
                    icon = Icons.Outlined.GridView
                )
                TypeFilterChip(
                    label = "Mots de passe",
                    selected = selectedType == VaultItemType.PASSWORD,
                    onClick = { selectedType = VaultItemType.PASSWORD },
                    icon = Icons.Outlined.Lock,
                    color = VaultColors.Primary
                )
                TypeFilterChip(
                    label = "Notes",
                    selected = selectedType == VaultItemType.NOTE,
                    onClick = { selectedType = VaultItemType.NOTE },
                    icon = Icons.Outlined.Description,
                    color = VaultColors.Secondary
                )
                TypeFilterChip(
                    label = "Fichiers",
                    selected = selectedType == VaultItemType.FILE,
                    onClick = { selectedType = VaultItemType.FILE },
                    icon = Icons.Outlined.AttachFile,
                    color = VaultColors.Warning
                )
            }

            if (uiState.searchQuery.isBlank() && selectedType == null) {
                // Show recent / suggestions when no query and no type filter
                RecentSuggestionsSection(items = uiState.items.take(5), onItemClick = onNavigateToDetail)
            } else {
                // Search results
                AnimatedContent(
                    targetState = filteredItems.isEmpty(),
                    label = "search_results"
                ) { isEmpty ->
                    if (isEmpty) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(top = 80.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            EmptyState(
                                icon = {
                                    Icon(
                                        Icons.Outlined.SearchOff,
                                        null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(56.dp)
                                    )
                                },
                                title = "Aucun résultat",
                                subtitle = "Aucun élément trouvé pour vos critères"
                            )
                        }
                    } else {
                        Column {
                            Text(
                                "${filteredItems.size} résultat(s)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                            )
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(filteredItems, key = { it.id }) { item ->
                                    SearchResultCard(
                                        item = item,
                                        query = uiState.searchQuery,
                                        onClick = { onNavigateToDetail(item.id) }
                                    )
                                }
                                item { Spacer(Modifier.height(16.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TypeFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color = MaterialTheme.colorScheme.primary
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        leadingIcon = {
            Icon(
                icon, null,
                modifier = Modifier.size(16.dp),
                tint = if (selected) color else MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = color.copy(alpha = 0.15f),
            selectedLabelColor = color,
            selectedLeadingIconColor = color
        )
    )
}

@Composable
private fun RecentSuggestionsSection(
    items: List<VaultItem>,
    onItemClick: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (items.isNotEmpty()) {
            Text(
                "Récents",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 1.sp
            )
            items.forEach { item ->
                SearchResultCard(
                    item = item,
                    query = "",
                    onClick = { onItemClick(item.id) }
                )
            }
        } else {
            Box(
                modifier = Modifier.fillMaxWidth().padding(top = 80.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Outlined.Search,
                        null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        "Tapez pour rechercher",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchResultCard(
    item: VaultItem,
    query: String,
    onClick: () -> Unit
) {
    val typeColor = when (item.type) {
        VaultItemType.PASSWORD -> VaultColors.Primary
        VaultItemType.NOTE -> VaultColors.Secondary
        VaultItemType.FILE -> VaultColors.Warning
    }
    val typeIcon = when (item.type) {
        VaultItemType.PASSWORD -> Icons.Outlined.Lock
        VaultItemType.NOTE -> Icons.Outlined.Description
        VaultItemType.FILE -> Icons.Outlined.AttachFile
    }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(typeColor.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(typeIcon, null, tint = typeColor, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    item.category,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (item.isFavorite) {
                Icon(
                    Icons.Outlined.Star,
                    null,
                    tint = Color(0xFFFFB347),
                    modifier = Modifier.size(16.dp)
                )
            }
            Icon(
                Icons.Outlined.ChevronRight,
                null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
