package com.example.rgr.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kpi.energymonitor.data.local.EnergyAlert
import com.kpi.energymonitor.data.local.EnergyReading
import com.kpi.energymonitor.data.repository.EnergyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EnergyUiState(
    val readings: List<EnergyReading> = emptyList(),
    val alerts: List<EnergyAlert> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val maxPowerThresholdKw: Double = 5.0,
    val tariffPerKwh: Double = 4.32,
    val estimatedCost: Double = 0.0
)

private data class LocalControlsState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val maxPowerThresholdKw: Double = 5.0,
    val tariffPerKwh: Double = 4.32,
    val estimatedCost: Double = 0.0
)

class EnergyViewModel(
    private val repository: EnergyRepository
) : ViewModel() {

    private val localState = MutableStateFlow(LocalControlsState())

    val uiState: StateFlow<EnergyUiState> = combine(
        repository.getReadings().catch { emit(emptyList()) },
        repository.getActiveAlerts().catch { emit(emptyList()) },
        localState
    ) { readings, alerts, controls ->
        EnergyUiState(
            readings = readings,
            alerts = alerts,
            isLoading = controls.isLoading,
            errorMessage = controls.errorMessage,
            maxPowerThresholdKw = controls.maxPowerThresholdKw,
            tariffPerKwh = controls.tariffPerKwh,
            estimatedCost = controls.estimatedCost
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EnergyUiState()
    )

    fun syncFromApi() {
        viewModelScope.launch {
            localState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.syncFromRemote(localState.value.maxPowerThresholdKw)
            result.onSuccess {
                localState.update { it.copy(isLoading = false) }
            }.onFailure { error ->
                localState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Нет связи с сервером: ${error.localizedMessage ?: "ошибка сети"}"
                    )
                }
            }
        }
    }

    fun simulateReading() {
        viewModelScope.launch {
            localState.update { it.copy(errorMessage = null) }
            repository.generateSimulatedReading(localState.value.maxPowerThresholdKw)
        }
    }

    fun addManualReading(
        voltage: Double,
        current: Double,
        frequency: Double,
        powerFactor: Double
    ) {
        if (voltage <= 0 || current < 0 || powerFactor !in 0.1..1.0) {
            localState.update { it.copy(errorMessage = "Некорректные входные параметры измерения") }
            return
        }
        viewModelScope.launch {
            val power = repository.calculateActivePowerKw(voltage, current, powerFactor)
            val reading = EnergyReading(
                timestamp = System.currentTimeMillis(),
                power = power,
                voltage = voltage,
                current = current,
                frequency = frequency,
                powerFactor = powerFactor,
                source = "MANUAL"
            )
            repository.saveReadingAndValidate(reading, localState.value.maxPowerThresholdKw)
            localState.update { it.copy(errorMessage = null) }
        }
    }

    fun acknowledgeAlert(alertId: Long) {
        viewModelScope.launch {
            repository.acknowledgeAlert(alertId)
        }
    }

    fun updateThreshold(newThresholdKw: Double) {
        if (newThresholdKw > 0.0) {
            localState.update { it.copy(maxPowerThresholdKw = newThresholdKw) }
        }
    }

    fun calculateCost(hours: Double, tariff: Double) {
        val avgPower = uiState.value.readings.map { it.power }.average().takeIf { !it.isNaN() } ?: 0.0
        val cost = repository.calculateEnergyCost(avgPower, hours, tariff)
        localState.update {
            it.copy(
                tariffPerKwh = tariff,
                estimatedCost = cost
            )
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun dismissError() {
        localState.update { it.copy(errorMessage = null) }
    }
}

class EnergyViewModelFactory(
    private val repository: EnergyRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(EnergyViewModel::class.java)) {
            return EnergyViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}