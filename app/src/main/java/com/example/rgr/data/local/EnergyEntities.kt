package com.example.rgr.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "energy_readings")
data class EnergyReading(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestamp: Long,
    val power: Double,       // кВт
    val voltage: Double,     // В
    val current: Double,     // А
    val frequency: Double,   // Гц
    val powerFactor: Double, // cos(phi)
    val source: String = "SENSOR"
)

@Entity(tableName = "energy_alerts")
data class EnergyAlert(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestamp: Long,
    val severity: String,    // "WARNING" или "CRITICAL"
    val message: String,
    val isAcknowledged: Boolean = false
)