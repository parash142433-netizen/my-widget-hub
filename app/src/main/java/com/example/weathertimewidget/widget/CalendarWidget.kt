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
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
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
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.weathertimewidget.MainActivity
import com.example.weathertimewidget.R
import com.example.weathertimewidget.data.AgendaEvent
import com.example.weathertimewidget.data.CalendarWidgetSettings
import com.example.weathertimewidget.data.CalendarWidgetStore

class CalendarWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = CalendarWidgetStore.readSettings(context)
        provideContent {
            val settings by CalendarWidgetStore.observeSettings(context).collectAsState(initial = initial)
            // Fetch up to 6 so tall resized agenda cards automatically reveal more events.
            val events = CalendarWidgetStore.readUpcomingEvents(context, 6)
            CalendarWidgetContent(settings, events, CalendarWidgetStore.hasPermission(context))
        }
    }
}

@Composable
private fun CalendarWidgetContent(
    settings: CalendarWidgetSettings,
    events: List<AgendaEvent>,
    hasPermission: Boolean
) {
    val context = LocalContext.current
    val size = LocalSize.current
    val isDark = ViceGlassRenderer.isDarkTheme(context)
    val bgBitmap = ViceGlassRenderer.renderBackgroundForSize(
        sizeDp = size,
        opacity = settings.glassOpacity,
        isDark = isDark,
        showPalmWatermark = settings.showPalmWatermark
    )
    val launchIntent = Intent(context, MainActivity::class.java).apply {
        putExtra(MainActivity.EXTRA_INITIAL_TAB, MainActivity.TAB_CALENDAR)
    }

    val isShort = size.height < 96.dp
    val isNarrow = size.width < 200.dp
    val showCount = when {
        isShort -> 1
        size.height >= 210.dp -> maxOf(settings.maxEvents, 5)
        size.height >= 165.dp -> maxOf(settings.maxEvents, 4)
        else -> settings.maxEvents.coerceIn(1, 3)
    }
    val visibleEvents = events.take(showCount)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(bgBitmap))
            .clickable(actionStartActivity(launchIntent))
            .padding(horizontal = if (isNarrow) 11.dp else 14.dp, vertical = if (isShort) 8.dp else 11.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = if (isNarrow) "AGENDA" else "NEXT AGENDA",
                style = TextStyle(
                    color = WeatherWidgetColors.accentCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = GlanceModifier.defaultWeight()
            )
            if (!isNarrow) {
                Text(
                    text = if (hasPermission) "${visibleEvents.size} UPCOMING" else "SAMPLE",
                    style = TextStyle(
                        color = WeatherWidgetColors.accentPink,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        if (!isShort) {
            Spacer(modifier = GlanceModifier.height(6.dp))
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(ImageProvider(R.drawable.widget_vice_divider))
            ) {}
        }
        Spacer(modifier = GlanceModifier.height(if (isShort) 4.dp else 7.dp))

        if (visibleEvents.isEmpty()) {
            Text(
                text = "No upcoming events",
                style = TextStyle(color = WeatherWidgetColors.mutedText, fontSize = 12.sp)
            )
        } else {
            visibleEvents.forEachIndexed { idx, event ->
                if (idx > 0) Spacer(modifier = GlanceModifier.height(5.dp))
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(ImageProvider(R.drawable.widget_pill_vice))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Text(
                        text = event.timeLabel,
                        style = TextStyle(
                            color = if (idx == 0) WeatherWidgetColors.accentPink else WeatherWidgetColors.accentCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = GlanceModifier.width(7.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = event.title,
                            maxLines = 1,
                            style = TextStyle(
                                color = WeatherWidgetColors.primaryText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                        if (size.height >= 165.dp && event.location.isNotBlank()) {
                            Text(
                                text = event.location,
                                maxLines = 1,
                                style = TextStyle(
                                    color = WeatherWidgetColors.mutedText,
                                    fontSize = 9.sp
                                )
                            )
                        }
                    }
                    if (!isNarrow) {
                        Spacer(modifier = GlanceModifier.width(6.dp))
                        Text(
                            text = event.relativeLabel,
                            maxLines = 1,
                            style = TextStyle(
                                color = WeatherWidgetColors.mutedText,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}

class CalendarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalendarWidget()
}
