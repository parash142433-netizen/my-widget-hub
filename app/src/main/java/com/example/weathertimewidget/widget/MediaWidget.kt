package com.example.weathertimewidget.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.weathertimewidget.MainActivity
import com.example.weathertimewidget.R
import com.example.weathertimewidget.data.MediaWidgetState
import com.example.weathertimewidget.data.MediaWidgetStore
import com.example.weathertimewidget.service.MediaControlHelper

class MediaPlayPauseAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        MediaControlHelper.sendCommand(context, MediaControlHelper.Command.PLAY_PAUSE)
    }
}

class MediaNextAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        MediaControlHelper.sendCommand(context, MediaControlHelper.Command.NEXT)
    }
}

class MediaPrevAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        MediaControlHelper.sendCommand(context, MediaControlHelper.Command.PREVIOUS)
    }
}

class MediaWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = MediaWidgetStore.read(context)
        provideContent {
            val state by MediaWidgetStore.observe(context).collectAsState(initial = initial)
            MediaWidgetContent(state)
        }
    }
}

@Composable
private fun MediaWidgetContent(state: MediaWidgetState) {
    val context = LocalContext.current
    val size = LocalSize.current
    val isDark = ViceGlassRenderer.isDarkTheme(context)
    val bgBitmap = ViceGlassRenderer.renderBackgroundForSize(
        sizeDp = size,
        opacity = state.glassOpacity,
        isDark = isDark,
        showPalmWatermark = state.showPalmWatermark
    )
    val launchIntent = Intent(context, MainActivity::class.java).apply {
        putExtra(MainActivity.EXTRA_INITIAL_TAB, MainActivity.TAB_MEDIA)
    }
    val isShort = size.height < 96.dp
    val isNarrow = size.width < 200.dp

    if (isShort && !isNarrow) {
        // Sleek 4x1 compact bar deck
        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(bgBitmap))
                .clickable(actionStartActivity(launchIntent))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .size(34.dp)
                    .background(ImageProvider(R.drawable.widget_vice_divider)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_music_note),
                    contentDescription = "Track icon",
                    modifier = GlanceModifier.size(18.dp)
                )
            }
            Spacer(modifier = GlanceModifier.width(10.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = state.title,
                    maxLines = 1,
                    style = TextStyle(
                        color = WeatherWidgetColors.primaryText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = state.artist,
                    maxLines = 1,
                    style = TextStyle(color = WeatherWidgetColors.mutedText, fontSize = 10.sp)
                )
            }
            Spacer(modifier = GlanceModifier.width(8.dp))
            Box(
                modifier = GlanceModifier
                    .background(ImageProvider(R.drawable.widget_refresh_vice))
                    .clickable(actionRunCallback<MediaPlayPauseAction>())
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (state.isPlaying) "PAUSE" else "PLAY",
                    style = TextStyle(
                        color = WeatherWidgetColors.accentCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            Spacer(modifier = GlanceModifier.width(6.dp))
            Box(
                modifier = GlanceModifier
                    .size(30.dp)
                    .background(ImageProvider(R.drawable.widget_pill_vice))
                    .clickable(actionRunCallback<MediaNextAction>()),
                contentAlignment = Alignment.Center
            ) {
                Text("►", style = TextStyle(color = WeatherWidgetColors.primaryText, fontSize = 11.sp))
            }
        }
    } else if (isNarrow) {
        // Compact 2x2 square mini player
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(bgBitmap))
                .clickable(actionStartActivity(launchIntent))
                .padding(12.dp),
            verticalAlignment = Alignment.Vertical.Top
        ) {
            Text(
                text = if (state.hasActiveSession) "NOW PLAYING" else "VICE RADIO",
                maxLines = 1,
                style = TextStyle(
                    color = WeatherWidgetColors.accentCyan,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = state.title,
                maxLines = 2,
                style = TextStyle(
                    color = WeatherWidgetColors.primaryText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = state.artist,
                maxLines = 1,
                style = TextStyle(color = WeatherWidgetColors.mutedText, fontSize = 11.sp)
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .background(ImageProvider(R.drawable.widget_refresh_vice))
                        .clickable(actionRunCallback<MediaPlayPauseAction>())
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (state.isPlaying) "PAUSE" else "PLAY",
                        style = TextStyle(
                            color = WeatherWidgetColors.accentCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Spacer(modifier = GlanceModifier.width(6.dp))
                Box(
                    modifier = GlanceModifier
                        .size(30.dp)
                        .background(ImageProvider(R.drawable.widget_pill_vice))
                        .clickable(actionRunCallback<MediaNextAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Text("►", style = TextStyle(color = WeatherWidgetColors.primaryText, fontSize = 11.sp))
                }
            }
        }
    } else {
        // Full 4x2 / tall media deck
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(bgBitmap))
                .clickable(actionStartActivity(launchIntent))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(46.dp)
                        .background(ImageProvider(R.drawable.widget_vice_divider)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_music_note),
                        contentDescription = "Track icon",
                        modifier = GlanceModifier.size(24.dp)
                    )
                }
                Spacer(modifier = GlanceModifier.width(12.dp))
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = if (state.hasActiveSession) "NOW PLAYING" else "VICE RADIO",
                        style = TextStyle(
                            color = WeatherWidgetColors.accentCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = state.title,
                        maxLines = 1,
                        style = TextStyle(
                            color = WeatherWidgetColors.primaryText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = state.artist,
                        maxLines = 1,
                        style = TextStyle(
                            color = WeatherWidgetColors.mutedText,
                            fontSize = 12.sp
                        )
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(10.dp))
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(ImageProvider(R.drawable.widget_vice_divider))
            ) {}
            Spacer(modifier = GlanceModifier.height(10.dp))

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    text = if (state.isPlaying) "PLAYING" else "PAUSED",
                    style = TextStyle(
                        color = WeatherWidgetColors.accentPink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                Box(
                    modifier = GlanceModifier
                        .size(34.dp)
                        .background(ImageProvider(R.drawable.widget_pill_vice))
                        .clickable(actionRunCallback<MediaPrevAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Text("◄", style = TextStyle(color = WeatherWidgetColors.primaryText, fontSize = 12.sp))
                }
                Spacer(modifier = GlanceModifier.width(8.dp))
                Box(
                    modifier = GlanceModifier
                        .background(ImageProvider(R.drawable.widget_refresh_vice))
                        .clickable(actionRunCallback<MediaPlayPauseAction>())
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (state.isPlaying) "PAUSE" else "PLAY",
                        style = TextStyle(
                            color = WeatherWidgetColors.accentCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Spacer(modifier = GlanceModifier.width(8.dp))
                Box(
                    modifier = GlanceModifier
                        .size(34.dp)
                        .background(ImageProvider(R.drawable.widget_pill_vice))
                        .clickable(actionRunCallback<MediaNextAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Text("►", style = TextStyle(color = WeatherWidgetColors.primaryText, fontSize = 12.sp))
                }
            }
        }
    }
}

class MediaWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MediaWidget()
}
