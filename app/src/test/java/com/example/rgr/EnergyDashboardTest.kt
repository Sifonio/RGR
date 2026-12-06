package com.example.rgr

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.rgr.data.local.EnergyReading
import com.example.rgr.ui.screens.DashboardScreen
import com.example.rgr.ui.viewmodel.EnergyUiState
import org.junit.Rule
import org.junit.Test

class EnergyDashboardTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun dashboardDisplaysPowerAndMetrics() {
        val sampleState = EnergyUiState(
            readings = listOf(
                EnergyReading(
                    id = 1,
                    timestamp = System.currentTimeMillis(),
                    power = 2.45,
                    voltage = 230.0,
                    current = 11.2,
                    frequency = 50.0,
                    powerFactor = 0.95
                )
            )
        )

        composeTestRule.setContent {
            DashboardScreen(
                uiState = sampleState,
                onSyncClick = {},
                onSimulateClick = {},
                onDismissError = {}
            )
        }

        composeTestRule.onNodeWithText("Активная мощность").assertIsDisplayed()
        composeTestRule.onNodeWithText("230.0 В").assertIsDisplayed()
    }
}