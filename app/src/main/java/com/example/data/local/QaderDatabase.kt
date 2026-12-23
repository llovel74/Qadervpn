package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ServerConfigEntity::class,
        SubscriptionEntity::class,
        NetworkSampleEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class QaderDatabase : RoomDatabase() {
    abstract fun serverConfigDao(): ServerConfigDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun networkSampleDao(): NetworkSampleDao

    companion object {
        @Volatile
        private var INSTANCE: QaderDatabase? = null

        fun getInstance(context: Context): QaderDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    QaderDatabase::class.java,
                    "qadervpn_secure.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
