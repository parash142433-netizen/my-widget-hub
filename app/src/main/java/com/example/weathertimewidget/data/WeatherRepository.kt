package com.example.weathertimewidget.data

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class GeocodedLocation(
    val displayName: String,
    val latitude: Double,
    val longitude: Double
)

object WeatherRepository {
    private const val TIMEOUT_MS = 8_000
    private val updatedFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())

    suspend fun fetchWeather(current: WeatherState): Result<WeatherState> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = buildString {
                    append("https://api.open-meteo.com/v1/forecast")
                    append("?latitude=${current.latitude}")
                    append("&longitude=${current.longitude}")
                    append("&current=temperature_2m,relative_humidity_2m,weather_code,is_day,wind_speed_10m")
                    append("&hourly=temperature_2m,weather_code,is_day")
                    append("&daily=temperature_2m_max,temperature_2m_min")
                    append("&timezone=auto&forecast_days=2")
                }

                val json = JSONObject(getRequest(url))
                val currentObj = json.getJSONObject("current")
                val tempC = currentObj.getDouble("temperature_2m")
                val humidity = currentObj.optInt("relative_humidity_2m", current.humidity)
                val windKph = currentObj.optDouble("wind_speed_10m", current.windKph)
                val wmoCode = currentObj.optInt("weather_code", 0)
                val isDay = currentObj.optInt("is_day", 1) == 1
                val currentTimeStr = currentObj.optString("time", "")

                val dailyObj = json.getJSONObject("daily")
                val highC = dailyObj.getJSONArray("temperature_2m_max").optDouble(0, tempC)
                val lowC = dailyObj.getJSONArray("temperature_2m_min").optDouble(0, tempC)

                val hourlySlots = parseUpcomingHourly(
                    hourlyObj = json.getJSONObject("hourly"),
                    currentTimeStr = currentTimeStr
                )

                current.copy(
                    tempC = tempC,
                    highC = highC,
                    lowC = lowC,
                    humidity = humidity,
                    windKph = windKph,
                    condition = WeatherCondition.fromWmoCode(wmoCode, isDay),
                    hourly = hourlySlots.ifEmpty { current.hourly },
                    updatedAtText = LocalTime.now().format(updatedFormatter),
                    isRefreshing = false,
                    isSampleData = false
                )
            }
        }

    suspend fun geocodeCity(query: String): Result<GeocodedLocation> =
        withContext(Dispatchers.IO) {
            runCatching {
                val encoded = URLEncoder.encode(query.trim(), Charsets.UTF_8.name())
                val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&format=json"
                val json = JSONObject(getRequest(url))
                val results = json.optJSONArray("results")
                    ?: error("City not found")
                if (results.length() == 0) error("City not found")

                val first = results.getJSONObject(0)
                val name = first.getString("name")
                val lat = first.getDouble("latitude")
                val lon = first.getDouble("longitude")
                GeocodedLocation(displayName = name, latitude = lat, longitude = lon)
            }
        }

    private fun parseUpcomingHourly(
        hourlyObj: JSONObject,
        currentTimeStr: String
    ): List<HourlySlot> {
        val times = hourlyObj.getJSONArray("time")
        val temps = hourlyObj.getJSONArray("temperature_2m")
        val codes = hourlyObj.getJSONArray("weather_code")
        val isDays = hourlyObj.optJSONArray("is_day")

        val nowPrefix = currentTimeStr.take(13) // YYYY-MM-DDTHH
        var startIndex = 0
        for (i in 0 until times.length()) {
            val t = times.getString(i)
            if (nowPrefix.isNotEmpty() && t.take(13) > nowPrefix) {
                startIndex = i
                break
            }
        }

        val out = mutableListOf<HourlySlot>()
        for (i in startIndex until minOf(startIndex + 4, times.length())) {
            val rawTime = times.getString(i)
            val label = runCatching {
                LocalDateTime.parse(rawTime)
                    .toLocalTime()
                    .format(DateTimeFormatter.ofPattern("HH:00", Locale.getDefault()))
            }.getOrElse { rawTime.takeLast(5) }

            val isDay = isDays?.optInt(i, 1) == 1
            val cond = WeatherCondition.fromWmoCode(codes.optInt(i, 0), isDay)
            out.add(HourlySlot(label, temps.optDouble(i, 0.0), cond))
        }
        return out
    }

    private fun getRequest(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                error("HTTP $code from weather service")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
