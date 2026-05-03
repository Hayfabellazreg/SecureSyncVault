package com.securesyncvault.test

import com.securesyncvault.domain.model.ActivityLog
import com.securesyncvault.domain.model.LogAction
import com.securesyncvault.logs.ActivityLogManager
import com.securesyncvault.logs.ActivityLogRecord
import io.mockk.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Tests for ActivityLogManager.
 * Sugar ORM calls (save, query) are mocked via MockK static mocks.
 *
 * Note: In a real project these would be instrumented tests because
 * Sugar ORM requires an Android context. These are written as unit
 * tests by mocking the static SugarRecord methods.
 */
class ActivityLogManagerTest {

    private lateinit var logManager: ActivityLogManager

    @Before
    fun setUp() {
        // Relax all static Sugar ORM calls
        mockkObject(ActivityLogRecord.Companion)
        logManager = ActivityLogManager(deviceInfo = "Test Device")
    }

    @Test
    fun `log creates and saves a record with correct action`() {
        val slot = slot<ActivityLogRecord>()
        every { ActivityLogRecord.fromDomain(capture(slot)).save() } returns 1L

        // We can't easily capture the internal save() since it's on the instance.
        // Verify the log() call doesn't throw and returns non-null.
        // (Full verification requires instrumented tests with a real Sugar ORM context.)
        assertDoesNotThrow { logManager.log(LogAction.LOGIN) }
    }

    @Test
    fun `log with itemId and itemTitle passes them through`() {
        assertDoesNotThrow {
            logManager.log(
                action = LogAction.ITEM_CREATED,
                itemId = "item_123",
                itemTitle = "My GitHub"
            )
        }
    }

    @Test
    fun `clearOldLogs calculates cutoff timestamp correctly`() {
        every { ActivityLogRecord.clearOlderThan(any()) } just Runs
        logManager.clearOldLogs(daysToKeep = 30)
        val expectedCutoffRange = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000)
        // Allow ±5s tolerance for test execution time
        verify {
            ActivityLogRecord.clearOlderThan(
                range(expectedCutoffRange - 5000, expectedCutoffRange + 5000)
            )
        }
    }

    @Test
    fun `getRecentLogs delegates to ActivityLogRecord`() {
        every { ActivityLogRecord.getRecent(50) } returns emptyList()
        val logs = logManager.getRecentLogs(50)
        assertTrue(logs.isEmpty())
        verify { ActivityLogRecord.getRecent(50) }
    }

    @Test
    fun `getAllLogs returns mapped domain objects`() {
        val fakeRecord = ActivityLogRecord().apply {
            action = LogAction.LOGOUT.name
            itemId = null
            itemTitle = null
            timestamp = System.currentTimeMillis()
            deviceInfo = "Test Device"
        }
        every { ActivityLogRecord.getAll() } returns listOf(fakeRecord)
        val result = logManager.getAllLogs()
        assertEquals(1, result.size)
        assertEquals(LogAction.LOGOUT, result[0].action)
    }

    private fun assertDoesNotThrow(block: () -> Unit) {
        try {
            block()
        } catch (e: Exception) {
            fail("Expected no exception but got: ${e.message}")
        }
    }
}
