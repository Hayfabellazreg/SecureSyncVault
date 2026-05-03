package com.securesyncvault.logs

import com.orm.SugarRecord
import com.orm.dsl.Column
import com.orm.dsl.Table
import com.securesyncvault.domain.model.ActivityLog
import com.securesyncvault.domain.model.LogAction
import java.util.Date

/**
 * Sugar ORM model for activity logs / historique.
 * Uses a separate ORM from Room to demonstrate multi-ORM architecture.
 */
@Table(name = "activity_logs")
class ActivityLogRecord : SugarRecord() {

    @Column(name = "action")
    var action: String = ""

    @Column(name = "item_id")
    var itemId: String? = null

    @Column(name = "item_title")
    var itemTitle: String? = null

    @Column(name = "timestamp")
    var timestamp: Long = System.currentTimeMillis()

    @Column(name = "device_info")
    var deviceInfo: String = ""

    @Column(name = "ip_address")
    var ipAddress: String? = null

    fun toDomain() = ActivityLog(
        id = id ?: 0,
        action = LogAction.valueOf(action),
        itemId = itemId,
        itemTitle = itemTitle,
        timestamp = Date(timestamp),
        deviceInfo = deviceInfo,
        ipAddress = ipAddress
    )

    companion object {
        fun fromDomain(log: ActivityLog) = ActivityLogRecord().apply {
            action = log.action.name
            itemId = log.itemId
            itemTitle = log.itemTitle
            timestamp = log.timestamp.time
            deviceInfo = log.deviceInfo
            ipAddress = log.ipAddress
        }

        fun getAll(): List<ActivityLogRecord> =
            findWithQuery(ActivityLogRecord::class.java, "SELECT * FROM activity_logs ORDER BY timestamp DESC")

        fun getByAction(logAction: LogAction): List<ActivityLogRecord> =
            find(ActivityLogRecord::class.java, "action = ?", logAction.name)

        fun getRecent(limit: Int): List<ActivityLogRecord> =
            findWithQuery(ActivityLogRecord::class.java, "SELECT * FROM activity_logs ORDER BY timestamp DESC LIMIT $limit")

        fun clearOlderThan(timestampMs: Long) {
            deleteAll(ActivityLogRecord::class.java, "timestamp < ?", timestampMs.toString())
        }
    }
}

/**
 * Manager class for Sugar ORM log operations
 */
class ActivityLogManager(
    private val deviceInfo: String = android.os.Build.MODEL
) {

    fun log(
        action: LogAction,
        itemId: String? = null,
        itemTitle: String? = null,
        ipAddress: String? = null
    ): ActivityLogRecord {
        return ActivityLogRecord.fromDomain(
            ActivityLog(
                action = action,
                itemId = itemId,
                itemTitle = itemTitle,
                timestamp = Date(),
                deviceInfo = deviceInfo,
                ipAddress = ipAddress
            )
        ).also { it.save() }
    }

    fun getAllLogs(): List<ActivityLog> =
        ActivityLogRecord.getAll().map { it.toDomain() }

    fun getRecentLogs(limit: Int = 50): List<ActivityLog> =
        ActivityLogRecord.getRecent(limit).map { it.toDomain() }

    fun getLogsByAction(action: LogAction): List<ActivityLog> =
        ActivityLogRecord.getByAction(action).map { it.toDomain() }

    fun clearOldLogs(daysToKeep: Int = 30) {
        val cutoff = System.currentTimeMillis() - (daysToKeep * 24 * 60 * 60 * 1000L)
        ActivityLogRecord.clearOlderThan(cutoff)
    }
}
