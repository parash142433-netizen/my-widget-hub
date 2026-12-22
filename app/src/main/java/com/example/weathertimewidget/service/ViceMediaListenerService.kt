package com.example.weathertimewidget.service

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.glance.appwidget.updateAll
import com.example.weathertimewidget.data.MediaWidgetStore
import com.example.weathertimewidget.widget.MediaWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class ViceMediaListenerService : NotificationListenerService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onListenerConnected() {
        super.onListenerConnected()
        syncActiveSession(applicationContext)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        syncActiveSession(applicationContext)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        syncActiveSession(applicationContext)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun syncActiveSession(context: Context) {
        serviceScope.launch {
            MediaControlHelper.syncNow(context)
        }
    }
}

object MediaControlHelper {
    enum class Command { PLAY_PAUSE, NEXT, PREVIOUS }

    fun isListenerEnabled(context: Context): Boolean {
        val flat = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        val component = ComponentName(context, ViceMediaListenerService::class.java).flattenToString()
        return flat.contains(component)
    }

    private fun getPrimaryController(context: Context): MediaController? {
        if (!isListenerEnabled(context)) return null
        return runCatching {
            val mgr = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val comp = ComponentName(context, ViceMediaListenerService::class.java)
            val sessions = mgr.getActiveSessions(comp)
            sessions.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            } ?: sessions.firstOrNull()
        }.getOrNull()
    }

    suspend fun syncNow(context: Context) {
        val controller = getPrimaryController(context)
        if (controller == null) {
            val current = MediaWidgetStore.read(context)
            if (current.hasActiveSession) {
                MediaWidgetStore.updatePlayback(
                    context = context,
                    title = "Midnight Ocean Drive",
                    artist = "Vice Radio FM",
                    sourceApp = "Sample Deck",
                    isPlaying = false,
                    hasActiveSession = false
                )
                MediaWidget().updateAll(context)
            }
            return
        }

        val metadata = controller.metadata
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?.takeIf { it.isNotBlank() } ?: "Unknown track"
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?.takeIf { it.isNotBlank() } ?: controller.packageName
        val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING

        MediaWidgetStore.updatePlayback(
            context = context,
            title = title,
            artist = artist,
            sourceApp = controller.packageName,
            isPlaying = isPlaying,
            hasActiveSession = true
        )
        MediaWidget().updateAll(context)
    }

    suspend fun sendCommand(context: Context, command: Command) {
        val controller = getPrimaryController(context)
        if (controller != null) {
            val controls = controller.transportControls
            when (command) {
                Command.PLAY_PAUSE -> {
                    val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
                    if (playing) controls.pause() else controls.play()
                }
                Command.NEXT -> controls.skipToNext()
                Command.PREVIOUS -> controls.skipToPrevious()
            }
            syncNow(context)
        } else if (command == Command.PLAY_PAUSE) {
            MediaWidgetStore.toggleSamplePlayPause(context)
            MediaWidget().updateAll(context)
        }
    }
}
