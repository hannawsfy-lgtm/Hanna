package com.hanna.netguard.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.hanna.netguard.data.local.entity.DeviceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DeviceDao {

    @Query("SELECT * FROM devices ORDER BY isRouter DESC, isOnline DESC, isBlocked DESC, lastSeenMs DESC")
    fun observeAllDevices(): Flow<List<DeviceEntity>>

    @Query("SELECT * FROM devices WHERE macAddress = :mac LIMIT 1")
    fun observeDeviceByMac(mac: String): Flow<DeviceEntity?>

    @Query("SELECT * FROM devices WHERE macAddress = :mac LIMIT 1")
    suspend fun getDeviceByMac(mac: String): DeviceEntity?

    @Query("SELECT * FROM devices")
    suspend fun getAllDevicesOnce(): List<DeviceEntity>

    @Query("SELECT * FROM devices WHERE isOnline = 1")
    suspend fun getOnlineDevicesOnce(): List<DeviceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDevice(device: DeviceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDevices(devices: List<DeviceEntity>)

    @Update
    suspend fun updateDevice(device: DeviceEntity)

    @Query("UPDATE devices SET isBlocked = :blocked WHERE macAddress = :mac")
    suspend fun setBlocked(mac: String, blocked: Boolean)

    @Query("UPDATE devices SET throttleLimitKbps = :limitKbps WHERE macAddress = :mac")
    suspend fun setThrottleLimit(mac: String, limitKbps: Int)

    @Query("UPDATE devices SET customAlias = :alias WHERE macAddress = :mac")
    suspend fun setCustomAlias(mac: String, alias: String?)

    @Query("UPDATE devices SET deviceType = :type WHERE macAddress = :mac")
    suspend fun setDeviceType(mac: String, type: String)

    @Query("UPDATE devices SET isGuest = :isGuest, guestAllowedStartHour = :startHour, guestAllowedEndHour = :endHour WHERE macAddress = :mac")
    suspend fun setGuestPolicy(mac: String, isGuest: Boolean, startHour: Int?, endHour: Int?)

    @Query("UPDATE devices SET isTrusted = :trusted WHERE macAddress = :mac")
    suspend fun setTrusted(mac: String, trusted: Boolean)

    @Query("UPDATE devices SET totalRxBytes = totalRxBytes + :rxDelta, totalTxBytes = totalTxBytes + :txDelta WHERE macAddress = :mac")
    suspend fun addTrafficBytes(mac: String, rxDelta: Long, txDelta: Long)

    @Query("UPDATE devices SET isOnline = 0 WHERE macAddress NOT IN (:onlineMacs)")
    suspend fun markOfflineExcept(onlineMacs: List<String>)

    @Query("UPDATE devices SET isOnline = 0")
    suspend fun markAllOffline()

    @Query("DELETE FROM devices WHERE isOnline = 0 AND isTrusted = 0 AND isBlocked = 0")
    suspend fun clearInactiveUnknownDevices()
}
