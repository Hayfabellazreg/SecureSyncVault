package com.securesyncvault

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import android.os.Build
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.activity.viewModels
import com.securesyncvault.navigation.VaultNavGraph
import com.securesyncvault.ui.theme.SecureSyncVaultTheme
import com.securesyncvault.viewmodel.AuthViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        android.util.Log.d("Vault_Debug", "MainActivity onCreate started")
        installSplashScreen()
        super.onCreate(savedInstanceState)
        android.util.Log.d("Vault_Debug", "super.onCreate finished")
        enableEdgeToEdge()

        // Request necessary permissions
        val permissionsToRequest = mutableListOf(Manifest.permission.CAMERA)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        val requestPermissionLauncher = registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->
            val cameraGranted = permissions[Manifest.permission.CAMERA] ?: false
            android.util.Log.d("Vault_Debug", "Camera permission granted: $cameraGranted")
        }

        requestPermissionLauncher.launch(permissionsToRequest.toTypedArray())

        // Debug: Print FCM Token on every launch
        com.google.firebase.messaging.FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                android.util.Log.d("Vault_Debug", "FCM Token: ${task.result}")
            } else {
                android.util.Log.e("Vault_Debug", "FCM Token failed: ${task.exception?.message}")
            }
        }
        setContent {
            android.util.Log.d("Vault_Debug", "setContent starting")
            SecureSyncVaultTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    android.util.Log.d("Vault_Debug", "Rendering VaultNavGraph")
                    VaultNavGraph()
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        authViewModel.lockVault()
    }
}
