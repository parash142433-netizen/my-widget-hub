package com.example.weathertimewidget.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.habitsWidgetDataStore by preferencesDataStore(name = "habits_widget_prefs")

data class HabitItem(
    val id: String,
    val title: String,
    val done: Boolean
)

data class HabitsWidgetState(
    val items: List<HabitItem> = defaultHabits(),
    val glassOpacity: Float = 0.48f,
    val showPalmWatermark: Boolean = true
) {
    fun completedCount(): Int = items.count { it.done }
    fun progressRatio(): Float =
        if (items.isEmpty()) 0f else completedCount().toFloat() / items.size.toFloat()

    companion object {
        fun defaultHabits(): List<HabitItem> = listOf(
            HabitItem("h1", "Hydrate 2L", true),
            HabitItem("h2", "30m Workout", false),
            HabitItem("h3", "Read 20 pages", false),
            HabitItem("h4", "No late scroll", false)
        )
    }
}

object HabitsStore {
    private val KEY_ITEMS = stringPreferencesKey("habits_json")
    private val KEY_OPACITY = floatPreferencesKey("glass_opacity")
    private val KEY_PALM = booleanPreferencesKey("show_palm_watermark")

    fun observe(context: Context): Flow<HabitsWidgetState> =
        context.applicationContext.habitsWidgetDataStore.data.map(::fromPrefs)

    suspend fun read(context: Context): HabitsWidgetState =
        fromPrefs(context.applicationContext.habitsWidgetDataStore.data.first())

    suspend fun toggleHabit(context: Context, id: String) {
        context.applicationContext.habitsWidgetDataStore.edit { prefs ->
            val current = decode(prefs[KEY_ITEMS])
            val next = current.map { if (it.id == id) it.copy(done = !it.done) else it }
            prefs[KEY_ITEMS] = encode(next)
        }
    }

    suspend fun addHabit(context: Context, title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        context.applicationContext.habitsWidgetDataStore.edit { prefs ->
            val current = decode(prefs[KEY_ITEMS])
            val next = current + HabitItem(
                id = UUID.randomUUID().toString().take(8),
                title = clean,
                done = false
            )
            prefs[KEY_ITEMS] = encode(next)
        }
    }

    suspend fun removeHabit(context: Context, id: String) {
        context.applicationContext.habitsWidgetDataStore.edit { prefs ->
            val current = decode(prefs[KEY_ITEMS])
            prefs[KEY_ITEMS] = encode(current.filterNot { it.id == id })
        }
    }

    suspend fun resetDay(context: Context) {
        context.applicationContext.habitsWidgetDataStore.edit { prefs ->
            val current = decode(prefs[KEY_ITEMS])
            prefs[KEY_ITEMS] = encode(current.map { it.copy(done = false) })
        }
    }

    suspend fun setGlassOpacity(context: Context, value: Float) {
        context.applicationContext.habitsWidgetDataStore.edit {
            it[KEY_OPACITY] = value.coerceIn(0.15f, 0.85f)
        }
    }

    suspend fun setShowPalm(context: Context, show: Boolean) {
        context.applicationContext.habitsWidgetDataStore.edit { it[KEY_PALM] = show }
    }

    private fun fromPrefs(prefs: Preferences) = HabitsWidgetState(
        items = decode(prefs[KEY_ITEMS]),
        glassOpacity = (prefs[KEY_OPACITY] ?: 0.48f).coerceIn(0.15f, 0.85f),
        showPalmWatermark = prefs[KEY_PALM] ?: true
    )

    private fun encode(items: List<HabitItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("done", item.done)
                }
            )
        }
        return arr.toString()
    }

    private fun decode(raw: String?): List<HabitItem> {
        if (raw.isNullOrBlank()) return HabitsWidgetState.defaultHabits()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        HabitItem(
                            id = obj.optString("id", "h$i"),
                            title = obj.optString("title", "Habit"),
                            done = obj.optBoolean("done", false)
                        )
                    )
                }
            }
        }.getOrDefault(HabitsWidgetState.defaultHabits())
    }
}
