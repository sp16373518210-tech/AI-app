package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        HostUserEntity::class,
        HostedProjectEntity::class,
        PaymentRecordEntity::class,
        AuditLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class HostPanelDatabase : RoomDatabase() {
    abstract fun dao(): HostPanelDao

    companion object {
        @Volatile
        private var INSTANCE: HostPanelDatabase? = null

        fun getInstance(context: Context): HostPanelDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HostPanelDatabase::class.java,
                    "hostpanel_local.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
