package com.hanna.netguard.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "devices")
data class DeviceEntity(
    @PrimaryKey
    val macAddress: String,
    val ipAddress: String,
    val hostname: String? = null,
    val customAlias: String? = null,
    val vendor: String = "Unknown Vendor",
    val deviceType: String = "unknown",
    val isOnline: Boolean = true,
    val isBlocked: Boolean = false,
    val isGuest: Boolean = false,
    val isTrusted: Boolean = false,
    val isRouter: Boolean = false,
    val isSelf: Boolean = false,
    val throttleLimitKbps: Int = 0, // 0 = unlimited
    val guestAllowedStartHour: Int? = null,
    val guestAllowedEndHour: Int? = null,
    val totalRxBytes: Long = 0L,
    val totalTxBytes: Long = 0L,
    val firstSeenMs: Long = System.currentTimeMillis(),
    val lastSeenMs: Long = System.currentTimeMillis(),
    val discoverySource: String = "ARP"
) {
    val displayName: String
        get() = customAlias?.takeIf { it.isNotBlank() }
            ?: hostname?.takeIf { it.isNotBlank() }
            ?: if (vendor != "Unknown Vendor") "$vendor Device" else ipAddress
}
