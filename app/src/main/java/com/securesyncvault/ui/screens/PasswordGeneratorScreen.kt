package com.securesyncvault.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.securesyncvault.ui.theme.VaultColors
import com.securesyncvault.viewmodel.VaultViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PasswordGeneratorScreen(
    onNavigateBack: () -> Unit,
    viewModel: VaultViewModel = hiltViewModel()
) {
    val clipboardManager = LocalClipboardManager.current
    var length by remember { mutableIntStateOf(16) }
    var includeLower by remember { mutableStateOf(true) }
    var includeUpper by remember { mutableStateOf(true) }
    var includeDigits by remember { mutableStateOf(true) }
    var includeSpecial by remember { mutableStateOf(true) }
    var generatedPassword by remember { mutableStateOf("") }
    var copied by remember { mutableStateOf(false) }

    // Generate on options change
    LaunchedEffect(length, includeLower, includeUpper, includeDigits, includeSpecial) {
        generatedPassword = viewModel.generatePassword(length, includeLower, includeUpper, includeDigits, includeSpecial)
    }

    val strength = remember(generatedPassword) {
        if (generatedPassword.isNotEmpty()) viewModel.evaluateStrength(generatedPassword) else null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Générateur de mot de passe", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, "Retour") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Password display
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = generatedPassword.ifEmpty { "Générez un mot de passe..." },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (generatedPassword.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant
                                else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (strength != null) {
                        com.securesyncvault.ui.components.PasswordStrengthBar(strength = strength)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                generatedPassword = viewModel.generatePassword(
                                    length, includeLower, includeUpper, includeDigits, includeSpecial
                                )
                                copied = false
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Générer")
                        }
                        Button(
                            onClick = {
                                if (generatedPassword.isNotEmpty()) {
                                    clipboardManager.setText(AnnotatedString(generatedPassword))
                                    copied = true
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (copied) VaultColors.Success else VaultColors.Primary,
                                contentColor = if (copied) MaterialTheme.colorScheme.onPrimary else androidx.compose.ui.graphics.Color(0xFF003828)
                            )
                        ) {
                            Icon(
                                if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                                null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (copied) "Copié !" else "Copier")
                        }
                    }
                }
            }

            // Length slider
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Longueur", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "$length caractères",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = VaultColors.Primary
                        )
                    }
                    Slider(
                        value = length.toFloat(),
                        onValueChange = { length = it.toInt(); copied = false },
                        valueRange = 8f..64f,
                        colors = SliderDefaults.colors(
                            thumbColor = VaultColors.Primary,
                            activeTrackColor = VaultColors.Primary
                        )
                    )
                }
            }

            // Character options
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Caractères inclus", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    OptionSwitch("Minuscules (a-z)", includeLower) { includeLower = it; copied = false }
                    OptionSwitch("Majuscules (A-Z)", includeUpper) { includeUpper = it; copied = false }
                    OptionSwitch("Chiffres (0-9)", includeDigits) { includeDigits = it; copied = false }
                    OptionSwitch("Symboles (!@#\$...)", includeSpecial) { includeSpecial = it; copied = false }
                }
            }
        }
    }
}

@Composable
private fun OptionSwitch(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = VaultColors.Primary,
                checkedTrackColor = VaultColors.Primary.copy(alpha = 0.4f)
            )
        )
    }
}
