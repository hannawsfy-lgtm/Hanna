package com.hanna.netguard.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.hanna.netguard.data.local.entity.ConnectionLogEntity
import com.hanna.netguard.data.local.entity.TrafficSampleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ConnectionLogDao {
    @Query("SELECT * FROM connection_logs WHERE deviceMac = :mac ORDER BY timestampMs DESC LIMIT :limit")
    fun observeLogsForDevice(mac: String, limit: Int = 50): Flow<List<ConnectionLogEntity>>

    @Query("SELECT * FROM connection_logs ORDER BY timestampMs DESC LIMIT :limit")
    fun observeRecentLogs(limit: Int = 100): Flow<List<ConnectionLogEntity>>

    @Insert
    suspend fun insertLog(log: ConnectionLogEntity)

    @Query("DELETE FROM connection_logs WHERE timestampMs < :olderThanMs")
    suspend fun pruneOlderThan(olderThanMs: Long)
}

@Dao
interface TrafficSampleDao {
    @Query("SELECT * FROM traffic_samples WHERE deviceMac = :mac ORDER BY timestampMs DESC LIMIT :limit")
    fun observeRecentSamples(mac: String, limit: Int = 24): Flow<List<TrafficSampleEntity>>

    @Insert
    suspend fun insertSample(sample: TrafficSampleEntity)

    @Query("DELETE FROM traffic_samples WHERE timestampMs < :olderThanMs")
    suspend fun pruneOlderThan(olderThanMs: Long)
}
