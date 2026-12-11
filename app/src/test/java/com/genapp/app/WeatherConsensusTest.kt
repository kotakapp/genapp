package com.genapp.app

import com.genapp.app.data.model.WeatherSourceReport
import com.genapp.app.data.repository.WeatherRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherConsensusTest {

    private val repository = WeatherRepository()

    @Test
    fun testConsensusCalculationAccuracy() {
        val reports = listOf(
            WeatherSourceReport(
                sourceName = "Open-Meteo",
                sourceUrl = "open-meteo.com",
                temperatureC = 10.0,
                feelsLikeC = 8.5,
                condition = "Пасмурно",
                humidityPercent = 70,
                windSpeedKmh = 12.0
            ),
            WeatherSourceReport(
                sourceName = "wttr.in",
                sourceUrl = "wttr.in",
                temperatureC = 10.4,
                feelsLikeC = 9.0,
                condition = "Пасмурно",
                humidityPercent = 72,
                windSpeedKmh = 13.0
            ),
            WeatherSourceReport(
                sourceName = "GFS Global",
                sourceUrl = "ncep.noaa.gov",
                temperatureC = 9.8,
                feelsLikeC = 8.0,
                condition = "Дождь",
                humidityPercent = 75,
                windSpeedKmh = 14.0
            ),
            WeatherSourceReport(
                sourceName = "ECMWF",
                sourceUrl = "ecmwf.int",
                temperatureC = 10.2,
                feelsLikeC = 8.8,
                condition = "Пасмурно",
                humidityPercent = 71,
                windSpeedKmh = 11.5
            )
        )

        val consensus = repository.calculateConsensus("Москва", reports)

        // Spreading is 10.4 - 9.8 = 0.6
        assertEquals(0.6, consensus.tempSpreadC, 0.01)
        // High confidence because spread <= 1.0
        assertEquals(98, consensus.confidencePercent)
        // Consensus condition is majority: "Пасмурно" (3 out of 4)
        assertEquals("Пасмурно", consensus.condition)
        // Consensus temp is approximately 10.1
        assertTrue(consensus.consensusTempC in 9.9..10.3)
        assertEquals(9.8, consensus.minTempC, 0.01)
        assertEquals(10.4, consensus.maxTempC, 0.01)
    }

    @Test
    fun testOutlierResistance() {
        val reports = listOf(
            WeatherSourceReport("Src1", "url1", 20.0, 19.0, "Ясно", 50, 10.0),
            WeatherSourceReport("Src2", "url2", 20.2, 19.2, "Ясно", 52, 10.0),
            WeatherSourceReport("Src3", "url3", 20.1, 19.1, "Ясно", 51, 10.0),
            WeatherSourceReport("Src4 (Outlier)", "url4", 25.0, 24.0, "Ясно", 45, 10.0)
        )

        val consensus = repository.calculateConsensus("London", reports)

        // Because weighted median is used, consensus temp shouldn't be pulled all the way to 25
        assertTrue("Consensus temp should resist outlier", consensus.consensusTempC < 22.0)
        assertEquals(20.0, consensus.minTempC, 0.01)
        assertEquals(25.0, consensus.maxTempC, 0.01)
        assertEquals(5.0, consensus.tempSpreadC, 0.01)
    }
}
