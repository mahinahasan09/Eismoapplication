package com.example.eismoapplication.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sync_metadata")
data class SyncMetadataEntity(
    @PrimaryKey
    val id: Int = SINGLETON_ID,
    val lastUpdatedMillis: Long
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}
