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
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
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
import com.example.weathertimewidget.data.SystemStatsSettings
import com.example.weathertimewidget.data.SystemStatsSnapshot
import com.example.weathertimewidget.data.SystemStatsStore

class RefreshSystemStatsAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        SystemStatsWidget().updateAll(context)
    }
}

class SystemStatsWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = SystemStatsStore.readSettings(context)
        provideContent {
            val settings by SystemStatsStore.observeSettings(context).collectAsState(initial = initial)
            val snapshot = SystemStatsStore.readSnapshot(context)
            SystemStatsContent(settings = settings, snapshot = snapshot)
        }
    }
}

@Composable
private fun SystemStatsContent(
    settings: SystemStatsSettings,
    snapshot: SystemStatsSnapshot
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
    val barBitmap = ViceGlassRenderer.renderProgressBar(snapshot.batteryPercent / 100f)

    val launchIntent = Intent(context, MainActivity::class.java).apply {
        putExtra(MainActivity.EXTRA_INITIAL_TAB, MainActivity.TAB_STATS)
    }
    val isWideStrip = size.width >= 210.dp && size.height < 100.dp
    val isTall = size.height >= 155.dp

    if (isWideStrip) {
        // Horizontal 4x1 strip layout
        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(bgBitmap))
                .clickable(actionStartActivity(launchIntent))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                    Text(
                        text = "${snapshot.batteryPercent}%",
                        style = TextStyle(
                            color = WeatherWidgetColors.primaryText,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Text(
                        text = if (snapshot.isCharging) "CHARGING" else "BATTERY",
                        style = TextStyle(
                            color = WeatherWidgetColors.accentPink,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = GlanceModifier.clickable(actionRunCallback<RefreshSystemStatsAction>())
                    )
                }
                Spacer(modifier = GlanceModifier.height(4.dp))
                Image(
                    provider = ImageProvider(barBitmap),
                    contentDescription = "Battery level",
                    modifier = GlanceModifier.fillMaxWidth().height(6.dp)
                )
            }
            Spacer(modifier = GlanceModifier.width(10.dp))
            StatPill("RAM", snapshot.ramLabel(), WeatherWidgetColors.accentCyan)
            if (settings.showStorage) {
                Spacer(modifier = GlanceModifier.width(6.dp))
                StatPill("DISK", "${snapshot.storageUsedPercent}%", WeatherWidgetColors.accentPink)
            }
        }
    } else {
        // Square 2x2 / tall 2x3+ stacked layout
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(bgBitmap))
                .clickable(actionStartActivity(launchIntent))
                .padding(12.dp),
            verticalAlignment = Alignment.Vertical.Top
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    text = "SYSTEM",
                    style = TextStyle(
                        color = WeatherWidgetColors.accentCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                Text(
                    text = if (snapshot.isCharging) "CHG" else "BAT",
                    style = TextStyle(
                        color = WeatherWidgetColors.accentPink,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = GlanceModifier.clickable(actionRunCallback<RefreshSystemStatsAction>())
                )
            }

            Spacer(modifier = GlanceModifier.defaultWeight())

            Column {
                Row(verticalAlignment = Alignment.Vertical.Top) {
                    Text(
                        text = "${snapshot.batteryPercent}",
                        style = TextStyle(
                            color = WeatherWidgetColors.primaryText,
                            fontSize = if (isTall) 38.sp else 30.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "%",
                        style = TextStyle(
                            color = WeatherWidgetColors.accentPink,
                            fontSize = if (isTall) 16.sp else 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Spacer(modifier = GlanceModifier.height(4.dp))
                Image(
                    provider = ImageProvider(barBitmap),
                    contentDescription = "Battery level",
                    modifier = GlanceModifier.fillMaxWidth().height(7.dp)
                )
            }

            Spacer(modifier = GlanceModifier.defaultWeight())

            if (isTall) {
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(ImageProvider(R.drawable.widget_pill_vice))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Text(
                        text = "MEMORY",
                        style = TextStyle(color = WeatherWidgetColors.mutedText, fontSize = 10.sp),
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Text(
                        text = snapshot.ramLabel(),
                        style = TextStyle(
                            color = WeatherWidgetColors.accentCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                if (settings.showStorage) {
                    Spacer(modifier = GlanceModifier.height(5.dp))
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(ImageProvider(R.drawable.widget_pill_vice))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.Vertical.CenterVertically
                    ) {
                        Text(
                            text = "STORAGE",
                            style = TextStyle(color = WeatherWidgetColors.mutedText, fontSize = 10.sp),
                            modifier = GlanceModifier.defaultWeight()
                        )
                        Text(
                            text = "${snapshot.storageUsedPercent}% USED",
                            style = TextStyle(
                                color = WeatherWidgetColors.accentPink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            } else {
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    StatPill(
                        label = "RAM",
                        value = snapshot.ramLabel(),
                        valueColor = WeatherWidgetColors.accentCyan,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    if (settings.showStorage) {
                        Spacer(modifier = GlanceModifier.width(5.dp))
                        StatPill(
                            label = "DISK",
                            value = "${snapshot.storageUsedPercent}%",
                            valueColor = WeatherWidgetColors.accentPink,
                            modifier = GlanceModifier.defaultWeight()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    valueColor: androidx.glance.unit.ColorProvider,
    modifier: GlanceModifier = GlanceModifier
) {
    Column(
        modifier = modifier
            .background(ImageProvider(R.drawable.widget_pill_vice))
            .padding(horizontal = 7.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally
    ) {
        Text(
            text = label,
            style = TextStyle(color = WeatherWidgetColors.mutedText, fontSize = 9.sp)
        )
        Text(
            text = value,
            maxLines = 1,
            style = TextStyle(
                color = valueColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

class SystemStatsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SystemStatsWidget()
}
