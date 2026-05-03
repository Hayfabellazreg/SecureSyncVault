package com.securesyncvault.ui.screens

import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import com.securesyncvault.ui.components.SecureTextField
import com.securesyncvault.ui.theme.VaultColors
import com.securesyncvault.viewmodel.AuthViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first

private fun vaultUnlockAuthenticators(): Int =
    BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

@Composable
fun BiometricLockScreen(
    viewModel: AuthViewModel,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showFallback by remember { mutableStateOf(false) }
    var masterPassword by remember { mutableStateOf("") }
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    LaunchedEffect(Unit) {
        snapshotFlow { lifecycleOwner.lifecycle.currentState }
            .filter { it.isAtLeast(Lifecycle.State.RESUMED) }
            .first()
        delay(250L)
        launchBiometricPrompt(
            context = context,
            onSuccess = {
                viewModel.clearError()
                viewModel.onBiometricSuccess()
                onUnlocked()
            },
            onFallback = { showFallback = true },
            onError = { msg -> viewModel.onBiometricFailure(msg) }
        )
    }

    com.securesyncvault.ui.components.IntruderCameraCapture(viewModel = viewModel)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(VaultColors.Primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Face,
                    contentDescription = null,
                    tint = VaultColors.Primary,
                    modifier = Modifier.size(48.dp)
                )
            }

            Spacer(Modifier.height(24.dp))

            Text(
                text = "Vault Locked",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Use face unlock or fingerprint to open your vault",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            errorMessage?.let { msg ->
                if (!showFallback) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(Modifier.height(40.dp))

            AnimatedContent(targetState = showFallback, label = "fallback") { isFallback ->
                if (isFallback) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Enter your master password",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        errorMessage?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }

                        SecureTextField(
                            value = masterPassword,
                            onValueChange = { masterPassword = it },
                            label = "Master Password",
                            isPassword = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = { viewModel.verifyMasterPassword(masterPassword) },
                            enabled = masterPassword.isNotBlank() && !isLoading,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Unlock Vault", fontWeight = FontWeight.SemiBold)
                            }
                        }

                        TextButton(onClick = { showFallback = false }) {
                            Icon(Icons.Outlined.Face, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Use face or fingerprint")
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.clearError()
                                launchBiometricPrompt(
                                    context,
                                    onSuccess = {
                                        viewModel.clearError()
                                        viewModel.onBiometricSuccess()
                                        onUnlocked()
                                    },
                                    onFallback = { showFallback = true },
                                    onError = { msg -> viewModel.onBiometricFailure(msg) }
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) {
                            Icon(Icons.Outlined.Face, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Unlock with biometrics", fontWeight = FontWeight.SemiBold)
                        }

                        TextButton(onClick = { showFallback = true }) {
                            Text("Use master password instead")
                        }
                    }
                }
            }
        }
    }
}

fun launchBiometricPrompt(
    context: android.content.Context,
    onSuccess: () -> Unit,
    onFallback: () -> Unit,
    onError: (String) -> Unit
) {
    val authenticators = vaultUnlockAuthenticators()
    val biometricManager = BiometricManager.from(context)
    val canAuthenticate = biometricManager.canAuthenticate(authenticators)

    if (canAuthenticate != BiometricManager.BIOMETRIC_SUCCESS) {
        onFallback()
        return
    }

    var currentContext = context
    var activity: FragmentActivity? = null
    while (currentContext is android.content.ContextWrapper) {
        if (currentContext is FragmentActivity) {
            activity = currentContext
            break
        }
        currentContext = currentContext.baseContext
    }

    if (activity == null) {
        onFallback()
        return
    }

    val executor = ContextCompat.getMainExecutor(context)
    val callback = object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
            onSuccess()
        }
        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
            if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                errorCode == BiometricPrompt.ERROR_USER_CANCELED) {
                onFallback()
            } else {
                onError(errString.toString())
            }
        }
        override fun onAuthenticationFailed() {
            onError("Authentication failed. Please try again.")
        }
    }

    val promptInfo = BiometricPrompt.PromptInfo.Builder()
        .setTitle("SecureSync Vault")
        .setSubtitle("Confirm your face or fingerprint")
        .setAllowedAuthenticators(authenticators)
        .build()

    BiometricPrompt(activity, executor, callback).authenticate(promptInfo)
}
