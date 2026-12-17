package com.example.eismoapplication.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [StationEntity::class, SyncMetadataEntity::class],
    version = 1,
    exportSchema = false
)
abstract class EismoDatabase : RoomDatabase() {
    abstract fun stationDao(): StationDao
}
