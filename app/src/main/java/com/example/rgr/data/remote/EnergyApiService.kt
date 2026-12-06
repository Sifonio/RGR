package com.example.rgr.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

data class TelemetryDto(
    val voltage: Double,
    val current: Double,
    val frequency: Double,
    val powerFactor: Double
)

interface EnergyApiService {
    @GET("telemetry/latest")
    suspend fun getLatestTelemetry(): TelemetryDto
}

object RetrofitClient {
    // Замените на реальный URL сервера телеметрии или mock-API
    private const val BASE_URL = "https://api.example-energy.local/v1/"

    val apiService: EnergyApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(EnergyApiService::class.java)
    }
}