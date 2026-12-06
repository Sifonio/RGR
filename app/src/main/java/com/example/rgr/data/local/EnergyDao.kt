package com.example.rgr.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EnergyDao {

    @Query("SELECT * FROM energy_readings ORDER BY timestamp DESC")
    fun getAllReadings(): Flow<List<EnergyReading>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReading(reading: EnergyReading)

    @Query("DELETE FROM energy_readings")
    suspend fun clearReadings()

    @Query("SELECT * FROM energy_alerts WHERE isAcknowledged = 0 ORDER BY timestamp DESC")
    fun getActiveAlerts(): Flow<List<EnergyAlert>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: EnergyAlert)

    @Query("UPDATE energy_alerts SET isAcknowledged = 1 WHERE id = :alertId")
    suspend fun acknowledgeAlert(alertId: Long)
}