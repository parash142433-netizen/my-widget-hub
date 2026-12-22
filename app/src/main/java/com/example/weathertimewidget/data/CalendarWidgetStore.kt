package com.example.weathertimewidget.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.calendarWidgetDataStore by preferencesDataStore(name = "calendar_widget_prefs")

data class AgendaEvent(
    val title: String,
    val timeLabel: String,
    val relativeLabel: String,
    val location: String
)

data class CalendarWidgetSettings(
    val glassOpacity: Float = 0.48f,
    val showPalmWatermark: Boolean = true,
    val maxEvents: Int = 3
)

object CalendarWidgetStore {
    private val KEY_OPACITY = floatPreferencesKey("glass_opacity")
    private val KEY_PALM = booleanPreferencesKey("show_palm_watermark")
    private val KEY_MAX_EVENTS = intPreferencesKey("max_events")

    fun observeSettings(context: Context): Flow<CalendarWidgetSettings> =
        context.applicationContext.calendarWidgetDataStore.data.map(::fromPrefs)

    suspend fun readSettings(context: Context): CalendarWidgetSettings =
        fromPrefs(context.applicationContext.calendarWidgetDataStore.data.first())

    suspend fun setGlassOpacity(context: Context, value: Float) {
        context.applicationContext.calendarWidgetDataStore.edit {
            it[KEY_OPACITY] = value.coerceIn(0.15f, 0.85f)
        }
    }

    suspend fun setShowPalm(context: Context, show: Boolean) {
        context.applicationContext.calendarWidgetDataStore.edit { it[KEY_PALM] = show }
    }

    suspend fun setMaxEvents(context: Context, count: Int) {
        context.applicationContext.calendarWidgetDataStore.edit {
            it[KEY_MAX_EVENTS] = count.coerceIn(1, 3)
        }
    }

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED

    fun readUpcomingEvents(context: Context, maxCount: Int): List<AgendaEvent> {
        if (!hasPermission(context)) {
            return sampleEvents().take(maxCount)
        }
        return runCatching {
            val nowMs = System.currentTimeMillis()
            val endMs = nowMs + 7L * 24L * 60L * 60L * 1000L
            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, nowMs)
            ContentUris.appendId(builder, endMs)

            val projection = arrayOf(
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.EVENT_LOCATION
            )

            val out = mutableListOf<AgendaEvent>()
            val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)

            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val titleIdx = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val locIdx = cursor.getColumnIndex(CalendarContract.Instances.EVENT_LOCATION)

                while (cursor.moveToNext() && out.size < maxCount) {
                    val title = cursor.getString(titleIdx).orEmpty().ifBlank { "Untitled event" }
                    val beginMs = cursor.getLong(beginIdx)
                    val location = cursor.getString(locIdx).orEmpty().ifBlank { "Calendar" }
                    val zdt = Instant.ofEpochMilli(beginMs).atZone(zone)
                    val diffMin = ((beginMs - nowMs) / 60_000L).coerceAtLeast(0L)
                    val rel = when {
                        diffMin < 60L -> "IN ${diffMin}M"
                        zdt.toLocalDate() == today -> "TODAY"
                        zdt.toLocalDate() == today.plusDays(1) -> "TOMORROW"
                        else -> zdt.dayOfWeek.name.take(3)
                    }
                    out.add(
                        AgendaEvent(
                            title = title,
                            timeLabel = zdt.toLocalTime().format(timeFmt),
                            relativeLabel = rel,
                            location = location
                        )
                    )
                }
            }
            out
        }.getOrDefault(sampleEvents().take(maxCount))
    }

    fun sampleEvents(): List<AgendaEvent> = listOf(
        AgendaEvent("Design sync", "19:00", "IN 35M", "Room B / Meet"),
        AgendaEvent("Evening gym run", "21:00", "TONIGHT", "Personal"),
        AgendaEvent("Sprint planning", "09:30", "TOMORROW", "Main office")
    )

    private fun fromPrefs(prefs: Preferences) = CalendarWidgetSettings(
        glassOpacity = (prefs[KEY_OPACITY] ?: 0.48f).coerceIn(0.15f, 0.85f),
        showPalmWatermark = prefs[KEY_PALM] ?: true,
        maxEvents = (prefs[KEY_MAX_EVENTS] ?: 3).coerceIn(1, 3)
    )
}
