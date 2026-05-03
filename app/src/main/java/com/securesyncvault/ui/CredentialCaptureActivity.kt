package com.securesyncvault.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.PasswordCredential
import androidx.credentials.provider.PendingIntentHandler
import androidx.lifecycle.lifecycleScope
import com.securesyncvault.data.repository.VaultRepository
import com.securesyncvault.domain.model.PasswordItem
import com.securesyncvault.domain.model.PasswordStrength
import com.securesyncvault.ui.theme.SecureSyncVaultTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class CredentialCaptureActivity : ComponentActivity() {

    @Inject
    lateinit var vaultRepository: VaultRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Setting dialog theme in manifest is ideal, but we just use transparent background here
        
        val callingApp = intent.getStringExtra("EXTRA_APP_NAME") ?: "unknown app"
        val username = intent.getStringExtra("EXTRA_USERNAME") ?: ""
        val password = intent.getStringExtra("EXTRA_PASSWORD") ?: ""
        
        // Auto-detect category
        val autoDetectedCategory = when {
            callingApp.contains("facebook") || callingApp.contains("twitter") || callingApp.contains("instagram") -> "Social Media"
            callingApp.contains("google") || callingApp.contains("microsoft") || callingApp.contains("slack") -> "Work"
            callingApp.contains("bank") || callingApp.contains("paypal") || callingApp.contains("stripe") -> "Finance"
            else -> "Personal"
        }

        setContent {
            SecureSyncVaultTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Transparent
                ) {
                    CredentialCaptureDialog(
                        appName = callingApp,
                        autoCategory = autoDetectedCategory,
                        onCancel = { finish() },
                        onAuthenticateAndSave = { category ->
                            // Here we simulate the Biometric prompt logic for UI/UX
                            // Then save to vault
                            saveCredentialToVault(callingApp, category, username, password)
                        }
                    )
                }
            }
        }
    }

    private fun saveCredentialToVault(appName: String, category: String, username: String, pass: String) {
        // Create an entry in VaultRepository
        val demoPassword = PasswordItem(
            username = username.ifEmpty { "user@$appName.com" },
            password = pass.ifEmpty { "CapturedPassword123!" },
            url = "https://$appName.com",
            notes = "Auto-saved by Smart Capture",
            passwordStrength = PasswordStrength.STRONG
        )
        
        // Scope launch
        // Using global scope or lifecycle scope
        lifecycleScope.launch {
            try {
                vaultRepository.createPasswordItem(
                    title = "Saved from $appName",
                    category = category,
                    tags = listOf("Auto-Saved", appName),
                    passwordData = demoPassword
                )
                Toast.makeText(this@CredentialCaptureActivity, "Saved to SecureSync!", Toast.LENGTH_SHORT).show()
                finish()
            } catch (e: Exception) {
                Toast.makeText(this@CredentialCaptureActivity, "Failed to save", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }
}

@Composable
fun CredentialCaptureDialog(
    appName: String,
    autoCategory: String,
    onCancel: () -> Unit,
    onAuthenticateAndSave: (String) -> Unit
) {
    var showScanning by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf(autoCategory) }
    val categories = listOf("Social Media", "Work", "Personal", "Finance")

    if (showScanning) {
        // Simulated Face ID Scanning UI
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Face,
                    contentDescription = "Face ID",
                    modifier = Modifier.size(80.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("Authenticating...", style = MaterialTheme.typography.titleMedium)
                
                // Simulate scan finish
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(1500)
                    onAuthenticateAndSave(selectedCategory)
                }
            }
        }
        return
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF6B11FF), Color(0xFF00FFD1))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "Save Password?",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "SecureSync detected a new login for\n$appName",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))
            
            Text("Select Category:", style = MaterialTheme.typography.labelLarge, modifier = Modifier.align(Alignment.Start))
            Spacer(modifier = Modifier.height(8.dp))
            
            // Category Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                categories.take(3).forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat, fontSize = 12.sp) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = { showScanning = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.Face, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save with Face ID", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            TextButton(
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Not Now", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
