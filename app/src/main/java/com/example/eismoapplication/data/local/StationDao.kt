package com.example.eismoapplication.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface StationDao {

    @Query("SELECT * FROM stations ORDER BY stationName ASC, id ASC")
    fun observeStations(): Flow<List<StationEntity>>

    @Query("SELECT lastUpdatedMillis FROM sync_metadata WHERE id = ${SyncMetadataEntity.SINGLETON_ID}")
    fun observeLastUpdatedMillis(): Flow<Long?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStations(stations: List<StationEntity>)

    @Query("DELETE FROM stations")
    suspend fun deleteAllStations()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMetadata(metadata: SyncMetadataEntity)

    @Query("DELETE FROM sync_metadata")
    suspend fun deleteMetadata()

    @Transaction
    suspend fun replaceCache(stations: List<StationEntity>, updatedAtMillis: Long) {
        deleteAllStations()
        insertStations(stations)
        upsertMetadata(SyncMetadataEntity(lastUpdatedMillis = updatedAtMillis))
    }

    @Transaction
    suspend fun clearCache() {
        deleteAllStations()
        deleteMetadata()
    }
}
