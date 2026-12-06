import com.kpi.energymonitor.data.local.EnergyAlert
import com.kpi.energymonitor.data.local.EnergyDao
import com.kpi.energymonitor.data.local.EnergyReading
import com.kpi.energymonitor.data.remote.EnergyApiService
import com.kpi.energymonitor.data.remote.TelemetryDto
import com.kpi.energymonitor.data.repository.EnergyRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class EnergyRepositoryTest {

    private lateinit var fakeDao: FakeEnergyDao
    private lateinit var repository: EnergyRepository

    @Before
    fun setup() {
        fakeDao = FakeEnergyDao()
        val fakeApi = object : EnergyApiService {
            override suspend fun getLatestTelemetry(): TelemetryDto {
                return TelemetryDto(voltage = 230.0, current = 10.0, frequency = 50.0, powerFactor = 0.95)
            }
        }
        repository = EnergyRepository(fakeDao, fakeApi)
    }

    @Test
    fun calculateActivePowerKw_returnsExpectedValue() {
        val power = repository.calculateActivePowerKw(voltage = 220.0, current = 10.0, powerFactor = 0.95)
        assertEquals(2.09, power, 0.01)
    }

    @Test
    fun calculateEnergyCost_returnsExpectedCost() {
        val cost = repository.calculateEnergyCost(powerKw = 2.5, hours = 10.0, tariffPerKwh = 4.32)
        assertEquals(108.0, cost, 0.01)
    }

    @Test
    fun saveReading_createsCriticalAlert_whenVoltageOutOfBounds() = runTest {
        val reading = EnergyReading(
            timestamp = 1_000L,
            power = 3.0,
            voltage = 195.0,
            current = 15.0,
            frequency = 50.0,
            powerFactor = 0.95
        )

        repository.saveReadingAndValidate(reading, maxPowerThresholdKw = 5.0)
        val alerts = repository.getActiveAlerts().first()

        assertEquals(1, alerts.size)
        assertEquals("CRITICAL", alerts.first().severity)
    }

    @Test
    fun syncFromRemote_savesReadingToDao() = runTest {
        val result = repository.syncFromRemote(maxPowerThresholdKw = 5.0)
        assertTrue(result.isSuccess)
        assertEquals(1, repository.getReadings().first().size)
    }
}

private class FakeEnergyDao : EnergyDao {
    private val readings = MutableStateFlow<List<EnergyReading>>(emptyList())
    private val alerts = MutableStateFlow<List<EnergyAlert>>(emptyList())

    override fun getAllReadings(): Flow<List<EnergyReading>> = readings

    override suspend fun insertReading(reading: EnergyReading) {
        readings.value = listOf(reading.copy(id = readings.value.size + 1L)) + readings.value
    }

    override suspend fun clearReadings() {
        readings.value = emptyList()
    }

    override fun getActiveAlerts(): Flow<List<EnergyAlert>> = alerts

    override suspend fun insertAlert(alert: EnergyAlert) {
        alerts.value = listOf(alert.copy(id = alerts.value.size + 1L)) + alerts.value
    }

    override suspend fun acknowledgeAlert(alertId: Long) {
        alerts.value = alerts.value.filterNot { it.id == alertId }
    }
}