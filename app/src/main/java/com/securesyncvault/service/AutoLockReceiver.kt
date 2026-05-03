package com.securesyncvault.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Receives the AUTO_LOCK broadcast sent by [AutoLockWorker] when the
 * inactivity timeout expires. The receiver simply re-broadcasts on the
 * main thread so MainActivity can react (it registers a second receiver
 * that calls authViewModel.logout()).
 *
 * Declared programmatically in MainActivity rather than in the manifest
 * to avoid waking the process unnecessarily.
 */
class AutoLockReceiver(
    private val onLock: () -> Unit
) : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action == ACTION_AUTO_LOCK) {
            onLock()
        }
    }

    companion object {
        const val ACTION_AUTO_LOCK = "com.securesyncvault.ACTION_AUTO_LOCK"
    }
}
