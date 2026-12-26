package com.hanna.netguard.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "connection_logs",
    foreignKeys = [
        ForeignKey(
            entity = DeviceEntity::class,
            parentColumns = ["macAddress"],
            childColumns = ["deviceMac"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("deviceMac"), Index("timestampMs")]
)
data class ConnectionLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val deviceMac: String,
    val eventType: String, // CONNECTED, DISCONNECTED, BLOCKED, UNBLOCKED, THROTTLED, GUEST_RESTRICTED, NEW_UNKNOWN
    val detail: String = "",
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "traffic_samples",
    foreignKeys = [
        ForeignKey(
            entity = DeviceEntity::class,
            parentColumns = ["macAddress"],
            childColumns = ["deviceMac"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("deviceMac"), Index("timestampMs")]
)
data class TrafficSampleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val deviceMac: String,
    val rxBytesDelta: Long,
    val txBytesDelta: Long,
    val timestampMs: Long = System.currentTimeMillis()
)
