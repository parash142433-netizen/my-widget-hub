package com.example.weathertimewidget.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.mediaWidgetDataStore by preferencesDataStore(name = "media_widget_prefs")

data class MediaWidgetState(
    val title: String = "Midnight Ocean Drive",
    val artist: String = "Vice Radio FM",
    val sourceApp: String = "Sample Deck",
    val isPlaying: Boolean = false,
    val hasActiveSession: Boolean = false,
    val glassOpacity: Float = 0.48f,
    val showPalmWatermark: Boolean = true
)

object MediaWidgetStore {
    private val KEY_TITLE = stringPreferencesKey("track_title")
    private val KEY_ARTIST = stringPreferencesKey("track_artist")
    private val KEY_SOURCE = stringPreferencesKey("source_app")
    private val KEY_PLAYING = booleanPreferencesKey("is_playing")
    private val KEY_ACTIVE = booleanPreferencesKey("has_active_session")
    private val KEY_OPACITY = floatPreferencesKey("glass_opacity")
    private val KEY_PALM = booleanPreferencesKey("show_palm_watermark")

    fun observe(context: Context): Flow<MediaWidgetState> =
        context.applicationContext.mediaWidgetDataStore.data.map(::fromPrefs)

    suspend fun read(context: Context): MediaWidgetState =
        fromPrefs(context.applicationContext.mediaWidgetDataStore.data.first())

    suspend fun updatePlayback(
        context: Context,
        title: String,
        artist: String,
        sourceApp: String,
        isPlaying: Boolean,
        hasActiveSession: Boolean
    ) {
        context.applicationContext.mediaWidgetDataStore.edit {
            it[KEY_TITLE] = title
            it[KEY_ARTIST] = artist
            it[KEY_SOURCE] = sourceApp
            it[KEY_PLAYING] = isPlaying
            it[KEY_ACTIVE] = hasActiveSession
        }
    }

    suspend fun setGlassOpacity(context: Context, value: Float) {
        context.applicationContext.mediaWidgetDataStore.edit {
            it[KEY_OPACITY] = value.coerceIn(0.15f, 0.85f)
        }
    }

    suspend fun setShowPalm(context: Context, show: Boolean) {
        context.applicationContext.mediaWidgetDataStore.edit { it[KEY_PALM] = show }
    }

    suspend fun toggleSamplePlayPause(context: Context) {
        context.applicationContext.mediaWidgetDataStore.edit {
            it[KEY_PLAYING] = !(it[KEY_PLAYING] ?: false)
        }
    }

    private fun fromPrefs(prefs: Preferences) = MediaWidgetState(
        title = prefs[KEY_TITLE] ?: "Midnight Ocean Drive",
        artist = prefs[KEY_ARTIST] ?: "Vice Radio FM",
        sourceApp = prefs[KEY_SOURCE] ?: "Sample Deck",
        isPlaying = prefs[KEY_PLAYING] ?: false,
        hasActiveSession = prefs[KEY_ACTIVE] ?: false,
        glassOpacity = (prefs[KEY_OPACITY] ?: 0.48f).coerceIn(0.15f, 0.85f),
        showPalmWatermark = prefs[KEY_PALM] ?: true
    )
}
