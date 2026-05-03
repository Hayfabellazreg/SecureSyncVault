package com.securesyncvault.di

import android.content.Context
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.WorkManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Provides WorkManager with Hilt-injected worker factory.
 * Required so @HiltWorker annotations work on SyncWorker and EncryptionWorker.
 */
@Module
@InstallIn(SingletonComponent::class)
object WorkManagerModule {

    @Provides
    @Singleton
    fun provideWorkManagerConfiguration(
        workerFactory: HiltWorkerFactory
    ): Configuration = Configuration.Builder()
        .setWorkerFactory(workerFactory)
        .build()
}

/**
 * Custom Application class initializer for WorkManager + Hilt.
 * VaultApplication must implement Configuration.Provider.
 */
interface WorkManagerConfigurator {
    fun getWorkManagerConfiguration(): Configuration
}
