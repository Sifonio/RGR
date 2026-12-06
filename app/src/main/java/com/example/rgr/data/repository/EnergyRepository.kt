package com.example.rgr.data.repository

import com.kpi.energymonitor.data.local.EnergyAlert
import com.kpi.energymonitor.data.local.EnergyDao
import com.kpi.energymonitor.data.local.EnergyReading
import com.kpi.energymonitor.data.remote.EnergyApiService
import kotlinx.coroutines.flow.Flow
import kotlin.math.roundToInt
import kotlin.random.Random

class EnergyRepository(
    private val dao: EnergyDao,
    private val apiService: EnergyApiService
) {

    fun getReadings(): Flow<List<EnergyReading>> = dao.getAllReadings()

    fun getActiveAlerts(): Flow<List<EnergyAlert>> = dao.getActiveAlerts()

    fun calculateActivePowerKw(
        voltage: Double,
        current: Double,
        powerFactor: Double
    ): Double {
        return (voltage * current * powerFactor) / 1000.0
    }

    fun calculateEnergyCost(
        powerKw: Double,
        hours: Double,
        tariffPerKwh: Double
    ): Double {
        return powerKw * hours * tariffPerKwh
    }

    suspend fun saveReadingAndValidate(
        reading: EnergyReading,
        maxPowerThresholdKw: Double = 5.0
    ) {
        dao.insertReading(reading)

        // Проверка отклонений по нормам качества электроэнергии (230 В +/- 10%)
        if (reading.voltage < 207.0 || reading.voltage > 253.0) {
            dao.insertAlert(
                EnergyAlert(
                    timestamp = reading.timestamp,
                    severity = "CRITICAL",
                    message = "Отклонение напряжения: ${round2(reading.voltage)} В (норма 207-253 В)"
                )
            )
        }

        if (reading.power > maxPowerThresholdKw) {
            dao.insertAlert(
                EnergyAlert(
                    timestamp = reading.timestamp,
                    severity = "WARNING",
                    message = "Превышен порог мощности: ${round2(reading.power)} кВт > $maxPowerThresholdKw кВт"
                )
            )
        }

        if (reading.frequency < 49.5 || reading.frequency > 50.5) {
            dao.insertAlert(
                EnergyAlert(
                    timestamp = reading.timestamp,
                    severity = "CRITICAL",
                    message = "Отклонение частоты сети: ${round2(reading.frequency)} Гц"
                )
            )
        }
    }

    suspend fun syncFromRemote(maxPowerThresholdKw: Double): Result<EnergyReading> {
        return try {
            val dto = apiService.getLatestTelemetry()
            val power = calculateActivePowerKw(dto.voltage, dto.current, dto.powerFactor)
            val reading = EnergyReading(
                timestamp = System.currentTimeMillis(),
                power = power,
                voltage = dto.voltage,
                current = dto.current,
                frequency = dto.frequency,
                powerFactor = dto.powerFactor,
                source = "REST_API"
            )
            saveReadingAndValidate(reading, maxPowerThresholdKw)
            Result.success(reading)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generateSimulatedReading(maxPowerThresholdKw: Double): EnergyReading {
        val voltage = Random.nextDouble(200.0, 258.0)
        val current = Random.nextDouble(4.0, 26.0)
        val powerFactor = Random.nextDouble(0.85, 0.99)
        val frequency = Random.nextDouble(49.4, 50.6)
        val power = calculateActivePowerKw(voltage, current, powerFactor)

        val reading = EnergyReading(
            timestamp = System.currentTimeMillis(),
            power = power,
            voltage = voltage,
            current = current,
            frequency = frequency,
            powerFactor = powerFactor,
            source = "SIMULATOR"
        )
        saveReadingAndValidate(reading, maxPowerThresholdKw)
        return reading
    }

    suspend fun acknowledgeAlert(alertId: Long) {
        dao.acknowledgeAlert(alertId)
    }

    suspend fun clearHistory() {

        dao.clearReadings()
    }

    private fun round2(value: Double): Double = (value * 100.0).roundToInt() / 100.0
}