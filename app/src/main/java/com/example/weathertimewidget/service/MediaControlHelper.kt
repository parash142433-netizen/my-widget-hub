package com.example.weathertimewidget.service

import android.content.Context
import android.media.AudioManager
import android.view.KeyEvent
import androidx.glance.appwidget.updateAll
import com.example.weathertimewidget.data.MediaWidgetStore
import com.example.weathertimewidget.widget.MediaWidget

/**
 * Play-Protect-safe media control helper using standard Android [AudioManager]
 * media key dispatch rather than NotificationListenerService / sensitive permissions.
 */
object MediaControlHelper {
    enum class Command { PLAY_PAUSE, NEXT, PREVIOUS }

    suspend fun sendCommand(context: Context, command: Command) {
        val audioManager = context.applicationContext
            .getSystemService(Context.AUDIO_SERVICE) as? AudioManager

        val keyCode = when (command) {
            Command.PLAY_PAUSE -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
            Command.NEXT -> KeyEvent.KEYCODE_MEDIA_NEXT
            Command.PREVIOUS -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
        }

        if (audioManager != null) {
            runCatching {
                audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
                audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
            }
        }

        if (command == Command.PLAY_PAUSE) {
            MediaWidgetStore.toggleSamplePlayPause(context)
            MediaWidget().updateAll(context)
        }
    }

    fun isMusicActive(context: Context): Boolean {
        val audioManager = context.applicationContext
            .getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        return audioManager?.isMusicActive ?: false
    }
}
