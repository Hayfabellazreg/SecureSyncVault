package com.securesyncvault.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.securesyncvault.data.local.dao.UserDao
import com.securesyncvault.data.local.dao.VaultItemDao
import com.securesyncvault.data.local.entities.Converters
import com.securesyncvault.data.local.entities.UserEntity
import com.securesyncvault.data.local.entities.VaultItemEntity

@Database(
    entities = [VaultItemEntity::class, UserEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class VaultDatabase : RoomDatabase() {
    abstract fun vaultItemDao(): VaultItemDao
    abstract fun userDao(): UserDao

    companion object {
        const val DATABASE_NAME = "secure_sync_vault.db"
    }
}
