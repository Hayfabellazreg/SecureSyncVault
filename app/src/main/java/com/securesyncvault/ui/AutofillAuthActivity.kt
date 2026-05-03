package com.securesyncvault.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.autofill.AutofillManager
import android.widget.Toast
import androidx.credentials.GetCredentialResponse
import androidx.credentials.PasswordCredential
import androidx.credentials.provider.PendingIntentHandler
import androidx.fragment.app.FragmentActivity
import com.securesyncvault.ui.screens.launchBiometricPrompt
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AutofillAuthActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // This activity is transparent
        
        launchBiometricPrompt(
            context = this,
            onSuccess = {
                val username = intent.getStringExtra("EXTRA_USERNAME") ?: ""
                val password = intent.getStringExtra("EXTRA_PASSWORD") ?: ""
                
                val resultData = Intent()
                
                // 1. Handle legacy Autofill Framework
                val usernameId = intent.getParcelableExtra<android.view.autofill.AutofillId>("EXTRA_USERNAME_ID")
                val passwordId = intent.getParcelableExtra<android.view.autofill.AutofillId>("EXTRA_PASSWORD_ID")
                
                if (usernameId != null || passwordId != null) {
                    val datasetBuilder = android.service.autofill.Dataset.Builder()
                    if (usernameId != null) {
                        datasetBuilder.setValue(usernameId, android.view.autofill.AutofillValue.forText(username))
                    }
                    if (passwordId != null) {
                        datasetBuilder.setValue(passwordId, android.view.autofill.AutofillValue.forText(password))
                    }
                    resultData.putExtra(AutofillManager.EXTRA_AUTHENTICATION_RESULT, datasetBuilder.build())
                }

                // 2. Handle modern Credential Manager
                val credential = PasswordCredential(username, password)
                val getCredentialResponse = GetCredentialResponse(credential)
                PendingIntentHandler.setGetCredentialResponse(resultData, getCredentialResponse)

                setResult(Activity.RESULT_OK, resultData)
                finish()
            },
            onFallback = {
                Toast.makeText(this, "Biometric required for autofill", Toast.LENGTH_SHORT).show()
                finish()
            },
            onError = { msg ->
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                finish()
            }
        )
    }
}
