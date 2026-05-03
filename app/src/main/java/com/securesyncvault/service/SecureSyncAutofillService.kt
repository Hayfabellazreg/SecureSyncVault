package com.securesyncvault.service

import android.app.PendingIntent
import android.app.assist.AssistStructure
import android.content.Intent
import android.os.CancellationSignal
import android.service.autofill.AutofillService
import android.service.autofill.Dataset
import android.service.autofill.FillCallback
import android.service.autofill.FillContext
import android.service.autofill.FillRequest
import android.service.autofill.FillResponse
import android.service.autofill.SaveCallback
import android.service.autofill.SaveInfo
import android.service.autofill.SaveRequest
import android.util.Log
import android.view.autofill.AutofillId
import android.view.autofill.AutofillValue
import android.widget.RemoteViews
import com.securesyncvault.R
import com.securesyncvault.data.repository.VaultRepository
import com.securesyncvault.domain.model.VaultItemType
import com.securesyncvault.ui.AutofillAuthActivity
import com.securesyncvault.ui.CredentialCaptureActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class SecureSyncAutofillService : AutofillService() {

    @Inject
    lateinit var vaultRepository: VaultRepository

    override fun onFillRequest(
        request: FillRequest,
        cancellationSignal: CancellationSignal,
        callback: FillCallback
    ) {
        val structure = request.fillContexts.last().structure
        val packageName = structure.activityComponent.packageName ?: ""
        
        // Find AutofillIds of fields
        var usernameId: AutofillId? = null
        var passwordId: AutofillId? = null
        
        traverseStructure(structure.getWindowNodeAt(0).rootViewNode) { node ->
            if (node.autofillHints?.contains(android.view.View.AUTOFILL_HINT_USERNAME) == true ||
                node.autofillHints?.contains(android.view.View.AUTOFILL_HINT_EMAIL_ADDRESS) == true) {
                usernameId = node.autofillId
            }
            if (node.autofillHints?.contains(android.view.View.AUTOFILL_HINT_PASSWORD) == true ||
                node.autofillType == android.view.View.AUTOFILL_TYPE_TEXT && node.isFocused && node.className?.contains("EditText") == true && node.text?.contains("*") == true) { // simplistic fallback
                passwordId = node.autofillId
            }
            
            // Backup detection via node ID entry or hint
            val hint = node.hint?.toString()?.lowercase() ?: ""
            if (usernameId == null && (hint.contains("email") || hint.contains("user"))) usernameId = node.autofillId
            if (passwordId == null && (hint.contains("password") || hint.contains("mot de passe") || hint.contains("pass"))) passwordId = node.autofillId
        }

        val responseBuilder = FillResponse.Builder()

        if (passwordId != null) {
            // 1. Fetch matching credentials for the current package
            runBlocking {
                try {
                    val allPasswords = vaultRepository.getItemsByType(VaultItemType.PASSWORD).first()
                    val matchingItems = allPasswords.filter { item ->
                        item.title.contains(packageName, ignoreCase = true) ||
                        item.tags.any { it.contains(packageName, ignoreCase = true) } ||
                        vaultRepository.decryptPasswordItem(item)?.url?.contains(packageName, ignoreCase = true) == true
                    }

                    matchingItems.forEach { item ->
                        val passwordData = vaultRepository.decryptPasswordItem(item)
                        if (passwordData != null) {
                            // Create presentation for the suggestion
                            val presentation = RemoteViews(this@SecureSyncAutofillService.packageName, R.layout.autofill_suggestion)
                            presentation.setTextViewText(R.id.suggestion_username, passwordData.username)
                            presentation.setTextViewText(R.id.suggestion_label, "SecureSync: ${item.title}")

                            // Create authentication intent
                            val authIntent = Intent(this@SecureSyncAutofillService, AutofillAuthActivity::class.java).apply {
                                putExtra("EXTRA_USERNAME", passwordData.username)
                                putExtra("EXTRA_PASSWORD", passwordData.password)
                                putExtra("EXTRA_USERNAME_ID", usernameId)
                                putExtra("EXTRA_PASSWORD_ID", passwordId)
                            }
                            
                            val pendingIntent = PendingIntent.getActivity(
                                this@SecureSyncAutofillService,
                                item.id.hashCode(),
                                authIntent,
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                            )

                            val datasetBuilder = Dataset.Builder()
                                .setAuthentication(pendingIntent.intentSender)
                            
                            if (usernameId != null) {
                                datasetBuilder.setValue(usernameId!!, null, presentation)
                            }
                            // We must set value for the field that triggered it
                            datasetBuilder.setValue(passwordId!!, null, presentation)

                            responseBuilder.addDataset(datasetBuilder.build())
                        }
                    }
                } catch (e: Exception) {
                    Log.e("SecureSyncAutofill", "Error fetching credentials", e)
                }
            }

            // 2. Setup SaveInfo for new credentials
            val requiredIds = if (usernameId != null) arrayOf(passwordId!!, usernameId!!) else arrayOf(passwordId!!)
            val saveInfo = SaveInfo.Builder(
                SaveInfo.SAVE_DATA_TYPE_PASSWORD or SaveInfo.SAVE_DATA_TYPE_USERNAME,
                requiredIds
            ).build()

            responseBuilder.setSaveInfo(saveInfo)
            callback.onSuccess(responseBuilder.build())
        } else {
            callback.onSuccess(null)
        }
    }

    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) {
        val context = request.fillContexts.last()
        val structure = context.structure
        
        var username = "unknown_user"
        var password = ""

        traverseStructure(structure.getWindowNodeAt(0).rootViewNode) { node ->
            val value = node.autofillValue
            if (value?.isText == true) {
                if (node.autofillHints?.contains(android.view.View.AUTOFILL_HINT_USERNAME) == true ||
                    node.autofillHints?.contains(android.view.View.AUTOFILL_HINT_EMAIL_ADDRESS) == true) {
                    username = value.textValue.toString()
                }
                if (node.autofillHints?.contains(android.view.View.AUTOFILL_HINT_PASSWORD) == true) {
                    password = value.textValue.toString()
                }
                
                // Backup parsing
                val hint = node.hint?.toString()?.lowercase() ?: ""
                if (hint.contains("password") || hint.contains("mot de passe")) password = value.textValue.toString()
                if (username == "unknown_user" && (hint.contains("email") || hint.contains("user"))) username = value.textValue.toString()
            }
        }

        if (password.isNotEmpty()) {
            val appName = structure.activityComponent.packageName ?: "unknown_app"
            val intent = Intent(this, CredentialCaptureActivity::class.java).apply {
                action = "com.securesyncvault.ACTION_CAPTURE_CREDENTIAL"
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK
                putExtra("EXTRA_USERNAME", username)
                putExtra("EXTRA_PASSWORD", password)
                putExtra("EXTRA_APP_NAME", appName)
            }
            startActivity(intent)
            callback.onSuccess()
        } else {
            callback.onFailure("Could not extract password")
        }
    }

    private fun traverseStructure(node: AssistStructure.ViewNode, onNode: (AssistStructure.ViewNode) -> Unit) {
        onNode(node)
        for (i in 0 until node.childCount) {
            traverseStructure(node.getChildAt(i), onNode)
        }
    }
}
