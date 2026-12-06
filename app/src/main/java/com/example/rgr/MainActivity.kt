package com.example.rgr

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.rgr.data.local.EnergyDatabase
import com.example.rgr.data.remote.RetrofitClient
import com.example.rgr.data.repository.EnergyRepository
import com.example.rgr.ui.navigation.EnergyApp
import com.example.rgr.ui.viewmodel.EnergyViewModel
import com.example.rgr.ui.viewmodel.EnergyViewModelFactory

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val database = EnergyDatabase.getDatabase(applicationContext)
        val repository = EnergyRepository(
            dao = database.energyDao(),
            apiService = RetrofitClient.apiService
        )
        val factory = EnergyViewModelFactory(repository)

        setContent {
            MaterialTheme {
                Surface {
                    val viewModel: EnergyViewModel = viewModel(factory = factory)
                    EnergyApp(viewModel = viewModel)
                }
            }
        }
    }
}