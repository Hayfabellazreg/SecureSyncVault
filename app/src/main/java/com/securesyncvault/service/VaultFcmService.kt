package com.securesyncvault.service

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class VaultFcmService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("VaultFcmService", "New token: $token")
        // TODO: Sync new token with the backend
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        Log.d("VaultFcmService", "Message from: ${message.from}")
        
        // Handle sync triggers or security alerts here
        message.data.let { data ->
            if (data.isNotEmpty()) {
                val action = data["action"]
                Log.d("VaultFcmService", "Action: $action")
            }
        }
    }
}
