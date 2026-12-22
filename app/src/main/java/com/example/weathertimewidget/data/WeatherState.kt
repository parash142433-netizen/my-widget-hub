package com.example.weathertimewidget.data

import kotlin.math.roundToInt
import org.json.JSONArray
import org.json.JSONObject

enum class WeatherCondition(val label: String) {
    CLEAR_DAY("Clear & sunny"),
    CLEAR_NIGHT("Clear night"),
    PARTLY_CLOUDY("Partly cloudy"),
    CLOUDY("Cloudy"),
    FOG("Foggy"),
    RAIN("Light showers"),
    SNOW("Snow"),
    STORM("Thunderstorm");

    companion object {
        fun fromWmoCode(code: Int, isDay: Boolean): WeatherCondition = when (code) {
            0, 1 -> if (isDay) CLEAR_DAY else CLEAR_NIGHT
            2 -> PARTLY_CLOUDY
            3 -> CLOUDY
            45, 48 -> FOG
            51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> RAIN
            71, 73, 75, 77, 85, 86 -> SNOW
            95, 96, 99 -> STORM
            else -> if (isDay) CLEAR_DAY else CLEAR_NIGHT
        }
    }
}

data class HourlySlot(
    val hourLabel: String,
    val tempC: Double,
    val condition: WeatherCondition
) {
    fun displayTemp(useFahrenheit: Boolean): Int {
        val value = if (useFahrenheit) tempC * 9.0 / 5.0 + 32.0 else tempC
        return value.roundToInt()
    }
}

data class WeatherState(
    val locationName: String = "Dhaka",
    val latitude: Double = 23.8103,
    val longitude: Double = 90.4125,
    val tempC: Double = 24.0,
    val highC: Double = 26.0,
    val lowC: Double = 15.0,
    val humidity: Int = 54,
    val windKph: Double = 9.0,
    val condition: WeatherCondition = WeatherCondition.CLEAR_DAY,
    val hourly: List<HourlySlot> = defaultHourly(),
    val useFahrenheit: Boolean = false,
    val glassOpacity: Float = 0.48f,
    val showPalmWatermark: Boolean = true,
    val updatedAtText: String = "Just now",
    val isRefreshing: Boolean = false,
    val isSampleData: Boolean = true
) {
    fun displayTemp(useF: Boolean = useFahrenheit): Int =
        (if (useF) tempC * 9.0 / 5.0 + 32.0 else tempC).roundToInt()

    fun displayHigh(useF: Boolean = useFahrenheit): Int =
        (if (useF) highC * 9.0 / 5.0 + 32.0 else highC).roundToInt()

    fun displayLow(useF: Boolean = useFahrenheit): Int =
        (if (useF) lowC * 9.0 / 5.0 + 32.0 else lowC).roundToInt()

    fun unitSymbol(): String = if (useFahrenheit) "°F" else "°C"

    fun hourlyToJson(): String {
        val array = JSONArray()
        hourly.take(4).forEach { slot ->
            array.put(
                JSONObject().apply {
                    put("hour", slot.hourLabel)
                    put("tempC", slot.tempC)
                    put("cond", slot.condition.name)
                }
            )
        }
        return array.toString()
    }

    companion object {
        fun defaultHourly(): List<HourlySlot> = listOf(
            HourlySlot("19:00", 23.0, WeatherCondition.CLEAR_DAY),
            HourlySlot("20:00", 21.0, WeatherCondition.PARTLY_CLOUDY),
            HourlySlot("21:00", 19.0, WeatherCondition.CLEAR_NIGHT),
            HourlySlot("22:00", 18.0, WeatherCondition.CLEAR_NIGHT)
        )

        fun hourlyFromJson(raw: String?): List<HourlySlot> {
            if (raw.isNullOrBlank()) return defaultHourly()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val condName = obj.optString("cond", WeatherCondition.CLEAR_DAY.name)
                        val cond = WeatherCondition.entries.firstOrNull { it.name == condName }
                            ?: WeatherCondition.CLEAR_DAY
                        add(
                            HourlySlot(
                                hourLabel = obj.optString("hour", "--:--"),
                                tempC = obj.optDouble("tempC", 20.0),
                                condition = cond
                            )
                        )
                    }
                }.ifEmpty { defaultHourly() }
            }.getOrDefault(defaultHourly())
        }
    }
}
