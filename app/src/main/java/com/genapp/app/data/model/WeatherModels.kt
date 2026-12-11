package com.genapp.app.data.model

data class WeatherSourceReport(
    val sourceName: String,
    val sourceUrl: String,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val condition: String,
    val humidityPercent: Int,
    val windSpeedKmh: Double,
    val isLive: Boolean = true,
    val providerType: String = "API"
)

data class ConsensusWeather(
    val city: String,
    val consensusTempC: Double,
    val feelsLikeC: Double,
    val minTempC: Double,
    val maxTempC: Double,
    val tempSpreadC: Double,
    val condition: String,
    val confidencePercent: Int,
    val agreementSummary: String,
    val humidityPercent: Int,
    val windSpeedKmh: Double,
    val sourceReports: List<WeatherSourceReport>,
    val timestampMs: Long = System.currentTimeMillis()
)
