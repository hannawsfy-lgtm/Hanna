package com.hanna.netguard.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.hanna.netguard.data.local.dao.ConnectionLogDao
import com.hanna.netguard.data.local.dao.DeviceDao
import com.hanna.netguard.data.local.dao.TrafficSampleDao
import com.hanna.netguard.data.local.entity.ConnectionLogEntity
import com.hanna.netguard.data.local.entity.DeviceEntity
import com.hanna.netguard.data.local.entity.TrafficSampleEntity

@Database(
    entities = [
        DeviceEntity::class,
        ConnectionLogEntity::class,
        TrafficSampleEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class HannaDatabase : RoomDatabase() {
    abstract fun deviceDao(): DeviceDao
    abstract fun connectionLogDao(): ConnectionLogDao
    abstract fun trafficSampleDao(): TrafficSampleDao

    companion object {
        @Volatile
        private var INSTANCE: HannaDatabase? = null

        fun getInstance(context: Context): HannaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HannaDatabase::class.java,
                    "hanna_netguard.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
