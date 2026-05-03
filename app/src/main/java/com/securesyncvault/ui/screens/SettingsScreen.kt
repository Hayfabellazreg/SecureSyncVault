package com.securesyncvault.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.securesyncvault.ui.theme.VaultColors
import com.securesyncvault.viewmodel.AuthViewModel
import com.securesyncvault.viewmodel.SettingsViewModel
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToExportImport: () -> Unit,
    onNavigateToTotpSetup: () -> Unit,
    authViewModel: AuthViewModel
) {
    val settingsViewModel: SettingsViewModel = hiltViewModel()
    val uiState by settingsViewModel.uiState.collectAsState()
    val context = LocalContext.current

    // Local UI state 
    var syncEnabled by remember { mutableStateOf(true) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Paramètres", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, "Retour") }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Spacer(Modifier.height(4.dp))

            // ─── Security Section ──────────────────────────────────────────
            SettingsSectionHeader("Sécurité")
            SettingsToggle(
                title = "Déverrouillage biométrique",
                subtitle = "Utilisez votre empreinte ou visage pour accéder au vault",
                isChecked = uiState.biometricEnabled,
                onCheckedChange = { newValue -> 
                    if (newValue) {
                        launchBiometricPrompt(
                            context = context,
                            onSuccess = { settingsViewModel.setBiometricEnabled(true) },
                            onFallback = { Toast.makeText(context, "Pas de sécurité biométrique disponible", Toast.LENGTH_SHORT).show() },
                            onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
                        )
                    } else {
                        settingsViewModel.setBiometricEnabled(false)
                    }
                },
                icon = Icons.Outlined.Fingerprint
            )

            var stealthEnabled by remember { 
                mutableStateOf(
                    try {
                        context.packageManager.getComponentEnabledSetting(
                            android.content.ComponentName(context, "com.securesyncvault.CalculatorAlias")
                        ) == android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    } catch (e: Exception) { false }
                ) 
            }
            SettingsToggle(
                title = "Mode Furtif",
                subtitle = "Masquer l'application en tant que Calculatrice",
                isChecked = stealthEnabled,
                onCheckedChange = { newValue -> 
                    stealthEnabled = newValue
                    val pm = context.packageManager
                    val mainAlias = android.content.ComponentName(context, "com.securesyncvault.MainActivity")
                    val calcAlias = android.content.ComponentName(context, "com.securesyncvault.CalculatorAlias")
                    if (newValue) {
                        pm.setComponentEnabledSetting(mainAlias, android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED, android.content.pm.PackageManager.DONT_KILL_APP)
                        pm.setComponentEnabledSetting(calcAlias, android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED, android.content.pm.PackageManager.DONT_KILL_APP)
                        Toast.makeText(context, "Mode furtif activé (l'icône va changer)", Toast.LENGTH_LONG).show()
                    } else {
                        pm.setComponentEnabledSetting(calcAlias, android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED, android.content.pm.PackageManager.DONT_KILL_APP)
                        pm.setComponentEnabledSetting(mainAlias, android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED, android.content.pm.PackageManager.DONT_KILL_APP)
                        Toast.makeText(context, "Mode furtif désactivé", Toast.LENGTH_SHORT).show()
                    }
                },
                icon = Icons.Outlined.VisibilityOff
            )

            SettingsNavItem(
                title = "Authentification 2FA",
                subtitle = "Sécurisez votre compte avec un code temporaire",
                icon = Icons.Outlined.Security,
                onClick = onNavigateToTotpSetup
            )

            // ─── Data Management Section ───────────────────────────────────
            SettingsSectionHeader("Gestion des données")
            SettingsNavItem(
                title = "Exporter / Importer",
                subtitle = "Sauvegarder ou restaurer vos données",
                icon = Icons.Outlined.Backup,
                onClick = onNavigateToExportImport
            )

            // ─── Sync Section ──────────────────────────────────────────────
            SettingsSectionHeader("Synchronisation")
            SettingsToggle(
                title = "Synchronisation cloud",
                subtitle = "Gardez vos données à jour sur tous vos appareils",
                isChecked = syncEnabled,
                onCheckedChange = { syncEnabled = it },
                icon = Icons.Outlined.CloudSync
            )

            // ─── App Info ──────────────────────────────────────────────────
            SettingsSectionHeader("Application")
            SettingsInfoItem(
                title = "Version",
                subtitle = "1.0.0 (build debug)",
                icon = Icons.Outlined.Info
            )
            SettingsInfoItem(
                title = "Politique de confidentialité",
                subtitle = "Voir nos engagements en matière de vie privée",
                icon = Icons.Outlined.Policy
            )

            // ─── Danger Zone ───────────────────────────────────────────────
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { showLogoutDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Outlined.Logout, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("Déconnexion", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            icon = { Icon(Icons.Outlined.Logout, null) },
            title = { Text("Se déconnecter ?") },
            text = { Text("Vous devrez vous authentifier à nouveau pour accéder à votre vault.") },
            confirmButton = {
                Button(
                    onClick = { authViewModel.logout(); showLogoutDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Déconnexion") }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("Annuler") }
            }
        )
    }
}

// ─── Helper composables ───────────────────────────────────────────────────────

@Composable
private fun SettingsSectionHeader(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = VaultColors.Primary,
        fontWeight = FontWeight.Bold,
        letterSpacing = androidx.compose.ui.unit.TextUnit(1.5f, androidx.compose.ui.unit.TextUnitType.Sp)
    )
}

@Composable
fun SettingsToggle(
    title: String,
    subtitle: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape)
                    .background(VaultColors.Primary.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = VaultColors.Primary, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = isChecked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = VaultColors.Primary
                )
            )
        }
    }
}

@Composable
private fun SettingsNavItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape)
                    .background(VaultColors.Primary.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = VaultColors.Primary, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingsInfoItem(title: String, subtitle: String, icon: ImageVector) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
