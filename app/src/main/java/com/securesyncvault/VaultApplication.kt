package com.securesyncvault

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.orm.SugarContext
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Application class — initialises Hilt, Sugar ORM, and WorkManager with Hilt.
 *
 * WorkManager is configured to use the Hilt-provided HiltWorkerFactory so that
 * @HiltWorker annotations function correctly on SyncWorker, EncryptionWorker, etc.
 */
@HiltAndroidApp
class VaultApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override fun onCreate() {
        super.onCreate()
        SugarContext.init(this)
    }

    override fun onTerminate() {
        SugarContext.terminate()
        super.onTerminate()
    }

    // WorkManager asks for our custom config here — no manual WorkManager.initialize() needed
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
