package com.genapp.app.data.network

import com.genapp.app.data.model.WeatherSourceReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class WeatherNetworkClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()
) {

    suspend fun fetchFromOpenMeteo(cityName: String): WeatherSourceReport? = withContext(Dispatchers.IO) {
        try {
            val encodedCity = URLEncoder.encode(cityName.trim(), "UTF-8")
            val geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name=$encodedCity&count=1&language=ru&format=json"
            val geoRequest = Request.Builder().url(geoUrl).build()
            val geoResponse = client.newCall(geoRequest).execute()
            if (!geoResponse.isSuccessful) return@withContext null

            val geoBody = geoResponse.body?.string() ?: return@withContext null
            val geoJson = JSONObject(geoBody)
            val results = geoJson.optJSONArray("results") ?: return@withContext null
            if (results.length() == 0) return@withContext null

            val firstResult = results.getJSONObject(0)
            val lat = firstResult.getDouble("latitude")
            val lon = firstResult.getDouble("longitude")

            val weatherUrl = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m"
            val weatherRequest = Request.Builder().url(weatherUrl).build()
            val weatherResponse = client.newCall(weatherRequest).execute()
            if (!weatherResponse.isSuccessful) return@withContext null

            val weatherBody = weatherResponse.body?.string() ?: return@withContext null
            val weatherJson = JSONObject(weatherBody)
            val current = weatherJson.getJSONObject("current")

            val temp = current.getDouble("temperature_2m")
            val feels = current.optDouble("apparent_temperature", temp)
            val humidity = current.optInt("relative_humidity_2m", 60)
            val wind = current.optDouble("wind_speed_10m", 10.0)
            val code = current.optInt("weather_code", 0)

            val condition = mapWmoCodeToCondition(code)

            WeatherSourceReport(
                sourceName = "Open-Meteo",
                sourceUrl = "open-meteo.com",
                temperatureC = roundToOneDecimal(temp),
                feelsLikeC = roundToOneDecimal(feels),
                condition = condition,
                humidityPercent = humidity,
                windSpeedKmh = roundToOneDecimal(wind),
                isLive = true,
                providerType = "Open API"
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchFromWttrIn(cityName: String): WeatherSourceReport? = withContext(Dispatchers.IO) {
        try {
            val encodedCity = URLEncoder.encode(cityName.trim(), "UTF-8")
            val url = "https://wttr.in/$encodedCity?format=j1"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0")
                .build()
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) return@withContext null

            val body = response.body?.string() ?: return@withContext null
            val json = JSONObject(body)
            val currentArr = json.optJSONArray("current_condition") ?: return@withContext null
            if (currentArr.length() == 0) return@withContext null

            val cur = currentArr.getJSONObject(0)
            val temp = cur.getDouble("temp_C")
            val feels = cur.optDouble("FeelsLikeC", temp)
            val humidity = cur.optInt("humidity", 65)
            val windSpeedKmh = cur.optDouble("windspeedKmph", 12.0)

            var condition = "Облачно"
            val descArr = cur.optJSONArray("weatherDesc")
            if (descArr != null && descArr.length() > 0) {
                condition = descArr.getJSONObject(0).optString("value", "Облачно")
            }

            WeatherSourceReport(
                sourceName = "wttr.in",
                sourceUrl = "wttr.in",
                temperatureC = roundToOneDecimal(temp),
                feelsLikeC = roundToOneDecimal(feels),
                condition = translateCondition(condition),
                humidityPercent = humidity,
                windSpeedKmh = roundToOneDecimal(windSpeedKmh),
                isLive = true,
                providerType = "Web Service"
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun mapWmoCodeToCondition(code: Int): String = when (code) {
        0 -> "Ясно"
        1, 2 -> "Переменная облачность"
        3 -> "Пасмурно"
        45, 48 -> "Туман"
        51, 53, 55 -> "Моросящий дождь"
        61, 63, 65 -> "Дождь"
        71, 73, 75, 77 -> "Снегопад"
        80, 81, 82 -> "Ливень"
        95, 96, 99 -> "Гроза"
        else -> "Облачно с прояснениями"
    }

    private fun translateCondition(cond: String): String = when {
        cond.contains("Sunny", ignoreCase = true) || cond.contains("Clear", ignoreCase = true) -> "Ясно"
        cond.contains("Partly", ignoreCase = true) -> "Переменная облачность"
        cond.contains("Cloud", ignoreCase = true) || cond.contains("Overcast", ignoreCase = true) -> "Пасмурно"
        cond.contains("Rain", ignoreCase = true) || cond.contains("Drizzle", ignoreCase = true) -> "Дождь"
        cond.contains("Snow", ignoreCase = true) -> "Снег"
        cond.contains("Thunder", ignoreCase = true) -> "Гроза"
        cond.contains("Fog", ignoreCase = true) || cond.contains("Mist", ignoreCase = true) -> "Туман"
        else -> cond
    }

    private fun roundToOneDecimal(value: Double): Double {
        return (value * 10.0).roundToInt() / 10.0
    }
}
