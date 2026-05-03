package com.securesyncvault.test.instrumented

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.securesyncvault.data.local.VaultDatabase
import com.securesyncvault.data.local.dao.VaultItemDao
import com.securesyncvault.data.local.entities.VaultItemEntity
import com.securesyncvault.domain.model.SyncStatus
import com.securesyncvault.domain.model.VaultItemType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Date

@RunWith(AndroidJUnit4::class)
class VaultDatabaseTest {

    private lateinit var db: VaultDatabase
    private lateinit var dao: VaultItemDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, VaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.vaultItemDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    // ─── Insert & Read ────────────────────────────────────────────────────

    @Test
    fun insertAndRetrieveItem() = runBlocking {
        val item = sampleItem("id_001", "GitHub", VaultItemType.PASSWORD)
        dao.insertItem(item)
        val retrieved = dao.getItemById("id_001")
        assertNotNull(retrieved)
        assertEquals("GitHub", retrieved!!.title)
    }

    @Test
    fun getAllItemsExcludesDeleted() = runBlocking {
        dao.insertItem(sampleItem("id_001", "Active item", VaultItemType.PASSWORD))
        dao.insertItem(sampleItem("id_002", "Deleted item", VaultItemType.NOTE))
        dao.softDelete("id_002")
        val items = dao.getAllItems().first()
        assertEquals(1, items.size)
        assertEquals("Active item", items[0].title)
    }

    @Test
    fun searchItemsByTitle() = runBlocking {
        dao.insertItem(sampleItem("id_001", "GitHub credentials", VaultItemType.PASSWORD))
        dao.insertItem(sampleItem("id_002", "Netflix password", VaultItemType.PASSWORD))
        dao.insertItem(sampleItem("id_003", "Work notes", VaultItemType.NOTE))
        val results = dao.searchItems("github").first()
        assertEquals(1, results.size)
        assertEquals("GitHub credentials", results[0].title)
    }

    @Test
    fun filterByType() = runBlocking {
        dao.insertItem(sampleItem("id_001", "Password 1", VaultItemType.PASSWORD))
        dao.insertItem(sampleItem("id_002", "Password 2", VaultItemType.PASSWORD))
        dao.insertItem(sampleItem("id_003", "A note", VaultItemType.NOTE))
        val passwords = dao.getItemsByType(VaultItemType.PASSWORD).first()
        assertEquals(2, passwords.size)
    }

    @Test
    fun filterFavorites() = runBlocking {
        dao.insertItem(sampleItem("id_001", "Fav item", VaultItemType.PASSWORD, isFavorite = true))
        dao.insertItem(sampleItem("id_002", "Normal item", VaultItemType.PASSWORD, isFavorite = false))
        val favs = dao.getFavoriteItems().first()
        assertEquals(1, favs.size)
        assertEquals("Fav item", favs[0].title)
    }

    // ─── Update ───────────────────────────────────────────────────────────

    @Test
    fun updateSyncStatus() = runBlocking {
        dao.insertItem(sampleItem("id_001", "Item", VaultItemType.PASSWORD))
        dao.updateSyncStatus("id_001", SyncStatus.SYNCED)
        val item = dao.getItemById("id_001")
        assertEquals(SyncStatus.SYNCED, item?.syncStatus)
    }

    @Test
    fun markAsSynced() = runBlocking {
        dao.insertItem(sampleItem("id_001", "Item 1", VaultItemType.PASSWORD, syncStatus = SyncStatus.PENDING_UPLOAD))
        dao.insertItem(sampleItem("id_002", "Item 2", VaultItemType.NOTE, syncStatus = SyncStatus.PENDING_UPLOAD))
        dao.markAsSynced(listOf("id_001", "id_002"))
        assertEquals(SyncStatus.SYNCED, dao.getItemById("id_001")?.syncStatus)
        assertEquals(SyncStatus.SYNCED, dao.getItemById("id_002")?.syncStatus)
    }

    @Test
    fun toggleFavoriteViaUpdate() = runBlocking {
        val item = sampleItem("id_001", "Item", VaultItemType.PASSWORD, isFavorite = false)
        dao.insertItem(item)
        dao.updateItem(item.copy(isFavorite = true))
        assertTrue(dao.getItemById("id_001")!!.isFavorite)
    }

    // ─── Delete ───────────────────────────────────────────────────────────

    @Test
    fun softDeleteSetsFlag() = runBlocking {
        dao.insertItem(sampleItem("id_001", "Item", VaultItemType.PASSWORD))
        dao.softDelete("id_001")
        val all = dao.getAllItems().first()
        assertTrue(all.none { it.id == "id_001" })
    }

    @Test
    fun hardDeleteRemovesRecord() = runBlocking {
        dao.insertItem(sampleItem("id_001", "Item", VaultItemType.PASSWORD))
        dao.hardDelete("id_001")
        assertNull(dao.getItemById("id_001"))
    }

    @Test
    fun getPendingSyncItems() = runBlocking {
        dao.insertItem(sampleItem("id_001", "Pending", VaultItemType.PASSWORD, syncStatus = SyncStatus.PENDING_UPLOAD))
        dao.insertItem(sampleItem("id_002", "Synced", VaultItemType.NOTE, syncStatus = SyncStatus.SYNCED))
        val pending = dao.getPendingSyncItems()
        assertEquals(1, pending.size)
        assertEquals("id_001", pending[0].id)
    }

    @Test
    fun getConflictItems() = runBlocking {
        dao.insertItem(sampleItem("id_001", "Conflict", VaultItemType.PASSWORD, syncStatus = SyncStatus.CONFLICT))
        dao.insertItem(sampleItem("id_002", "Normal", VaultItemType.NOTE, syncStatus = SyncStatus.SYNCED))
        val conflicts = dao.getConflictItems().first()
        assertEquals(1, conflicts.size)
        assertEquals("id_001", conflicts[0].id)
    }

    // ─── Helper ───────────────────────────────────────────────────────────

    private fun sampleItem(
        id: String,
        title: String,
        type: VaultItemType,
        isFavorite: Boolean = false,
        syncStatus: SyncStatus = SyncStatus.PENDING_UPLOAD
    ) = VaultItemEntity(
        id = id,
        type = type,
        title = title,
        category = "Test",
        tags = listOf("unit-test"),
        isFavorite = isFavorite,
        createdAt = Date(),
        updatedAt = Date(),
        syncStatus = syncStatus,
        version = 1,
        encryptedData = "iv_placeholder:cipher_placeholder",
        isDeleted = false
    )
}
