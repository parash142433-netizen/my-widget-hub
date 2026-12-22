package com.example.weathertimewidget.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.weatherDataStore by preferencesDataStore(name = "weather_widget_prefs")

object WeatherStore {
    val KEY_LOCATION = stringPreferencesKey("location_name")
    val KEY_LAT = doublePreferencesKey("latitude")
    val KEY_LON = doublePreferencesKey("longitude")
    val KEY_TEMP_C = doublePreferencesKey("temp_c")
    val KEY_HIGH_C = doublePreferencesKey("high_c")
    val KEY_LOW_C = doublePreferencesKey("low_c")
    val KEY_HUMIDITY = intPreferencesKey("humidity")
    val KEY_WIND_KPH = doublePreferencesKey("wind_kph")
    val KEY_CONDITION = stringPreferencesKey("condition")
    val KEY_HOURLY_JSON = stringPreferencesKey("hourly_json")
    val KEY_USE_FAHRENHEIT = booleanPreferencesKey("use_fahrenheit")
    val KEY_GLASS_OPACITY = floatPreferencesKey("glass_opacity")
    val KEY_SHOW_PALM = booleanPreferencesKey("show_palm_watermark")
    val KEY_UPDATED_AT = stringPreferencesKey("updated_at")
    val KEY_IS_REFRESHING = booleanPreferencesKey("is_refreshing")
    val KEY_IS_SAMPLE = booleanPreferencesKey("is_sample")

    fun observe(context: Context): Flow<WeatherState> =
        context.applicationContext.weatherDataStore.data.map(::fromPreferences)

    suspend fun read(context: Context): WeatherState =
        fromPreferences(context.applicationContext.weatherDataStore.data.first())

    suspend fun save(context: Context, state: WeatherState) {
        context.applicationContext.weatherDataStore.edit { prefs ->
            prefs[KEY_LOCATION] = state.locationName
            prefs[KEY_LAT] = state.latitude
            prefs[KEY_LON] = state.longitude
            prefs[KEY_TEMP_C] = state.tempC
            prefs[KEY_HIGH_C] = state.highC
            prefs[KEY_LOW_C] = state.lowC
            prefs[KEY_HUMIDITY] = state.humidity
            prefs[KEY_WIND_KPH] = state.windKph
            prefs[KEY_CONDITION] = state.condition.name
            prefs[KEY_HOURLY_JSON] = state.hourlyToJson()
            prefs[KEY_USE_FAHRENHEIT] = state.useFahrenheit
            prefs[KEY_GLASS_OPACITY] = state.glassOpacity.coerceIn(0.15f, 0.85f)
            prefs[KEY_SHOW_PALM] = state.showPalmWatermark
            prefs[KEY_UPDATED_AT] = state.updatedAtText
            prefs[KEY_IS_REFRESHING] = state.isRefreshing
            prefs[KEY_IS_SAMPLE] = state.isSampleData
        }
    }

    suspend fun toggleUnit(context: Context): WeatherState {
        var updated = WeatherState()
        context.applicationContext.weatherDataStore.edit { prefs ->
            val next = !(prefs[KEY_USE_FAHRENHEIT] ?: false)
            prefs[KEY_USE_FAHRENHEIT] = next
            updated = fromPreferences(prefs)
        }
        return updated
    }

    suspend fun setGlassOpacity(context: Context, opacity: Float) {
        context.applicationContext.weatherDataStore.edit { prefs ->
            prefs[KEY_GLASS_OPACITY] = opacity.coerceIn(0.15f, 0.85f)
        }
    }

    suspend fun setShowPalmWatermark(context: Context, show: Boolean) {
        context.applicationContext.weatherDataStore.edit { prefs ->
            prefs[KEY_SHOW_PALM] = show
        }
    }

    suspend fun setRefreshing(context: Context, refreshing: Boolean) {
        context.applicationContext.weatherDataStore.edit { prefs ->
            prefs[KEY_IS_REFRESHING] = refreshing
        }
    }

    suspend fun updateLocation(
        context: Context,
        name: String,
        latitude: Double,
        longitude: Double
    ) {
        context.applicationContext.weatherDataStore.edit { prefs ->
            prefs[KEY_LOCATION] = name
            prefs[KEY_LAT] = latitude
            prefs[KEY_LON] = longitude
        }
    }

    private fun fromPreferences(prefs: Preferences): WeatherState {
        val condName = prefs[KEY_CONDITION] ?: WeatherCondition.CLEAR_DAY.name
        val condition = WeatherCondition.entries.firstOrNull { it.name == condName }
            ?: WeatherCondition.CLEAR_DAY

        return WeatherState(
            locationName = prefs[KEY_LOCATION] ?: "Dhaka",
            latitude = prefs[KEY_LAT] ?: 23.8103,
            longitude = prefs[KEY_LON] ?: 90.4125,
            tempC = prefs[KEY_TEMP_C] ?: 24.0,
            highC = prefs[KEY_HIGH_C] ?: 26.0,
            lowC = prefs[KEY_LOW_C] ?: 15.0,
            humidity = prefs[KEY_HUMIDITY] ?: 54,
            windKph = prefs[KEY_WIND_KPH] ?: 9.0,
            condition = condition,
            hourly = WeatherState.hourlyFromJson(prefs[KEY_HOURLY_JSON]),
            useFahrenheit = prefs[KEY_USE_FAHRENHEIT] ?: false,
            glassOpacity = (prefs[KEY_GLASS_OPACITY] ?: 0.48f).coerceIn(0.15f, 0.85f),
            showPalmWatermark = prefs[KEY_SHOW_PALM] ?: true,
            updatedAtText = prefs[KEY_UPDATED_AT] ?: "Sample",
            isRefreshing = prefs[KEY_IS_REFRESHING] ?: false,
            isSampleData = prefs[KEY_IS_SAMPLE] ?: true
        )
    }
}
