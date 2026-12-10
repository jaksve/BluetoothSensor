package com.example.bluetoothsensor.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MeasurementDao {
    @Insert
    suspend fun insertMeasurement(measurement: MeasurementEntity): Long

    @Insert
    suspend fun insertSamples(samples: List<SampleEntity>)

    @Query("UPDATE measurements SET endedAt = :endedAt WHERE id = :id")
    suspend fun updateEndTime(id: Long, endedAt: Long)

    @Transaction
    @Query("SELECT * FROM measurements ORDER BY startedAt DESC")
    fun getAllWithSamples(): Flow<List<MeasurementWithSamples>>

    @Transaction
    @Query("SELECT * FROM measurements WHERE id = :id")
    fun getWithSamples(id: Long): Flow<MeasurementWithSamples?>
}
