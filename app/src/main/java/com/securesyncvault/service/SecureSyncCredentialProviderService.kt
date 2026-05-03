package com.securesyncvault.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import android.os.CancellationSignal
import android.os.OutcomeReceiver
import android.util.Log
import androidx.credentials.PasswordCredential
import androidx.credentials.exceptions.*
import androidx.credentials.provider.*
import com.securesyncvault.data.repository.VaultRepository
import com.securesyncvault.domain.model.VaultItemType
import com.securesyncvault.ui.AutofillAuthActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class SecureSyncCredentialProviderService : CredentialProviderService() {

    @Inject
    lateinit var vaultRepository: VaultRepository

    override fun onBeginGetCredentialRequest(
        request: BeginGetCredentialRequest,
        cancellationSignal: CancellationSignal,
        callback: OutcomeReceiver<BeginGetCredentialResponse, GetCredentialException>
    ) {
        val callingApp = request.callingAppInfo?.packageName ?: ""
        Log.d("SecureSync_CP", "Autofill request for: $callingApp")
        
        runBlocking {
            try {
                val allPasswords = vaultRepository.getItemsByType(VaultItemType.PASSWORD).first()
                
                // Improved matching: check if the app name (like 'facebook') is in the package name
                val matchingItems = allPasswords.filter { item ->
                    val titleLower = item.title.lowercase()
                    val packageLower = callingApp.lowercase()
                    
                    val titleMatch = titleLower.isNotEmpty() && packageLower.contains(titleLower)
                    val tagMatch = item.tags.any { tag -> packageLower.contains(tag.lowercase()) }
                    
                    val passwordData = vaultRepository.decryptPasswordItem(item)
                    val urlMatch = passwordData?.url?.lowercase()?.let { url ->
                        packageLower.contains(url) || url.contains(packageLower)
                    } ?: false

                    titleMatch || tagMatch || urlMatch
                }

                Log.d("SecureSync_CP", "Found ${matchingItems.size} matching items")

                val credentialEntries = mutableListOf<CredentialEntry>()

                matchingItems.forEach { item ->
                    val passwordData = vaultRepository.decryptPasswordItem(item)
                    if (passwordData != null) {
                        val authIntent = Intent(this@SecureSyncCredentialProviderService, AutofillAuthActivity::class.java).apply {
                            putExtra("EXTRA_USERNAME", passwordData.username)
                            putExtra("EXTRA_PASSWORD", passwordData.password)
                        }
                        
                        val pendingIntent = PendingIntent.getActivity(
                            this@SecureSyncCredentialProviderService,
                            item.id.hashCode(),
                            authIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                        )

                        val entry = PasswordCredentialEntry.Builder(
                            this@SecureSyncCredentialProviderService,
                            passwordData.username,
                            pendingIntent,
                            BeginGetPasswordOption(
                                id = item.id,
                                allowedUserIds = setOf(passwordData.username),
                                candidateQueryData = Bundle()
                            )
                        )
                        .setDisplayName(item.title)
                        .build()

                        credentialEntries.add(entry)
                    }
                }

                callback.onResult(BeginGetCredentialResponse(credentialEntries))
                
            } catch (e: Exception) {
                Log.e("SecureSync_CP", "Error fetching credentials", e)
                callback.onError(GetCredentialUnknownException(e.message))
            }
        }
    }

    override fun onBeginCreateCredentialRequest(
        request: BeginCreateCredentialRequest,
        cancellationSignal: CancellationSignal,
        callback: OutcomeReceiver<BeginCreateCredentialResponse, CreateCredentialException>
    ) {
        callback.onError(CreateCredentialUnsupportedException("Not implemented"))
    }

    override fun onClearCredentialStateRequest(
        request: ProviderClearCredentialStateRequest,
        cancellationSignal: CancellationSignal,
        callback: OutcomeReceiver<Void?, ClearCredentialException>
    ) {
        callback.onResult(null)
    }
}
