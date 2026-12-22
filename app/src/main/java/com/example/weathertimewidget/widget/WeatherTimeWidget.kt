package com.example.weathertimewidget.widget

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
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
import com.example.weathertimewidget.data.HourlySlot
import com.example.weathertimewidget.data.WeatherCondition
import com.example.weathertimewidget.data.WeatherState
import com.example.weathertimewidget.data.WeatherStore
import kotlin.math.roundToInt

class WeatherTimeWidget : GlanceAppWidget() {

    // Exact mode supplies the live resized DpSize whenever the user drags handles.
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initialState = WeatherStore.read(context)
        provideContent {
            val state by WeatherStore.observe(context).collectAsState(initial = initialState)
            WeatherTimeWidgetContent(state)
        }
    }
}

@Composable
private fun WeatherTimeWidgetContent(state: WeatherState) {
    val context = LocalContext.current
    val size = LocalSize.current
    val isDark = ViceGlassRenderer.isDarkTheme(context)
    val glassBitmap = ViceGlassRenderer.renderBackgroundForSize(
        sizeDp = size,
        opacity = state.glassOpacity,
        isDark = isDark,
        showPalmWatermark = state.showPalmWatermark
    )

    val isShort = size.height < 96.dp
    val isNarrow = size.width < 200.dp
    val isTall = size.height >= 165.dp
    val launchIntent = Intent(context, MainActivity::class.java).apply {
        putExtra(MainActivity.EXTRA_INITIAL_TAB, MainActivity.TAB_WEATHER)
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(glassBitmap))
            .clickable(actionStartActivity(launchIntent))
            .padding(horizontal = if (isNarrow) 11.dp else 14.dp, vertical = if (isShort) 8.dp else 12.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        if (isNarrow && !isTall) {
            // Compact 2x2 / 2x1 layout
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.Vertical.Top
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Text(
                        text = state.locationName.uppercase(),
                        maxLines = 1,
                        style = TextStyle(
                            color = WeatherWidgetColors.accentCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Image(
                        provider = ImageProvider(R.drawable.ic_refresh),
                        contentDescription = "Refresh weather",
                        modifier = GlanceModifier
                            .size(15.dp)
                            .clickable(actionRunCallback<RefreshWeatherAction>()),
                        colorFilter = ColorFilter.tint(WeatherWidgetColors.accentPink)
                    )
                }
                Spacer(modifier = GlanceModifier.defaultWeight())
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .clickable(actionRunCallback<ToggleUnitAction>()),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Image(
                        provider = ImageProvider(conditionDrawable(state.condition)),
                        contentDescription = state.condition.label,
                        modifier = GlanceModifier.size(28.dp)
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Text(
                        text = "${state.displayTemp()}${state.unitSymbol()}",
                        style = TextStyle(
                            color = WeatherWidgetColors.primaryText,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                if (!isShort) {
                    Spacer(modifier = GlanceModifier.height(2.dp))
                    Text(
                        text = state.condition.label.uppercase(),
                        maxLines = 1,
                        style = TextStyle(
                            color = WeatherWidgetColors.mutedText,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        } else {
            // Standard 4x1 / 4x2 / 4x3+ adaptive layout
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Column(
                    modifier = GlanceModifier.defaultWeight(),
                    horizontalAlignment = Alignment.Horizontal.Start
                ) {
                    Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_location),
                            contentDescription = "Location",
                            modifier = GlanceModifier.size(13.dp),
                            colorFilter = ColorFilter.tint(WeatherWidgetColors.accentPink)
                        )
                        Spacer(modifier = GlanceModifier.width(4.dp))
                        Text(
                            text = state.locationName.uppercase(),
                            maxLines = 1,
                            style = TextStyle(
                                color = WeatherWidgetColors.mutedText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Spacer(modifier = GlanceModifier.height(2.dp))
                    AndroidRemoteViews(
                        remoteViews = RemoteViews(context.packageName, R.layout.widget_clock_block)
                    )
                }

                Spacer(modifier = GlanceModifier.width(8.dp))

                Column(
                    horizontalAlignment = Alignment.Horizontal.End,
                    modifier = GlanceModifier.clickable(actionRunCallback<ToggleUnitAction>())
                ) {
                    Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                        Image(
                            provider = ImageProvider(conditionDrawable(state.condition)),
                            contentDescription = state.condition.label,
                            modifier = GlanceModifier.size(if (isShort) 28.dp else 34.dp)
                        )
                        Spacer(modifier = GlanceModifier.width(5.dp))
                        Row(verticalAlignment = Alignment.Vertical.Top) {
                            Text(
                                text = "${state.displayTemp()}",
                                style = TextStyle(
                                    color = WeatherWidgetColors.primaryText,
                                    fontSize = if (isShort) 23.sp else 27.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = state.unitSymbol(),
                                style = TextStyle(
                                    color = WeatherWidgetColors.accentPink,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    if (!isShort) {
                        Spacer(modifier = GlanceModifier.height(2.dp))
                        Text(
                            text = state.condition.label.uppercase(),
                            maxLines = 1,
                            style = TextStyle(
                                color = WeatherWidgetColors.primaryText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "H:${state.displayHigh()}° L:${state.displayLow()}° • ${state.humidity}%",
                            maxLines = 1,
                            style = TextStyle(
                                color = WeatherWidgetColors.mutedText,
                                fontSize = 10.sp
                            )
                        )
                    }
                }
            }

            if (!isShort) {
                Spacer(modifier = GlanceModifier.height(8.dp))
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(ImageProvider(R.drawable.widget_vice_divider))
                ) {}
                Spacer(modifier = GlanceModifier.height(8.dp))

                val chipCount = when {
                    size.width >= 340.dp -> 4
                    size.width >= 260.dp -> 4
                    else -> 3
                }
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    state.hourly.take(chipCount).forEachIndexed { index, slot ->
                        if (index > 0) Spacer(modifier = GlanceModifier.width(5.dp))
                        HourlyForecastChip(
                            slot = slot,
                            useFahrenheit = state.useFahrenheit,
                            modifier = GlanceModifier.defaultWeight()
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Box(
                        modifier = GlanceModifier
                            .size(32.dp)
                            .background(ImageProvider(R.drawable.widget_refresh_vice))
                            .clickable(actionRunCallback<RefreshWeatherAction>()),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_refresh),
                            contentDescription = if (state.isRefreshing) "Refreshing" else "Refresh weather",
                            modifier = GlanceModifier.size(16.dp),
                            colorFilter = ColorFilter.tint(WeatherWidgetColors.accentPink)
                        )
                    }
                }

                if (isTall) {
                    Spacer(modifier = GlanceModifier.height(10.dp))
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(ImageProvider(R.drawable.widget_pill_vice))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.Vertical.CenterVertically
                    ) {
                        Text(
                            text = "WIND ${state.windKph.roundToInt()} KM/H",
                            style = TextStyle(
                                color = WeatherWidgetColors.accentCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = GlanceModifier.defaultWeight()
                        )
                        Text(
                            text = "HUMIDITY ${state.humidity}%",
                            style = TextStyle(
                                color = WeatherWidgetColors.accentPink,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = GlanceModifier.defaultWeight()
                        )
                        Text(
                            text = state.updatedAtText.uppercase(),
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

@Composable
private fun HourlyForecastChip(
    slot: HourlySlot,
    useFahrenheit: Boolean,
    modifier: GlanceModifier = GlanceModifier
) {
    Column(
        modifier = modifier
            .background(ImageProvider(R.drawable.widget_pill_vice))
            .padding(vertical = 5.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally
    ) {
        Text(
            text = slot.hourLabel,
            maxLines = 1,
            style = TextStyle(
                color = WeatherWidgetColors.accentCyan,
                fontSize = 10.sp
            )
        )
        Spacer(modifier = GlanceModifier.height(2.dp))
        Image(
            provider = ImageProvider(conditionDrawable(slot.condition)),
            contentDescription = slot.condition.label,
            modifier = GlanceModifier.size(18.dp)
        )
        Spacer(modifier = GlanceModifier.height(2.dp))
        Text(
            text = "${slot.displayTemp(useFahrenheit)}°",
            maxLines = 1,
            style = TextStyle(
                color = WeatherWidgetColors.primaryText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

@DrawableRes
private fun conditionDrawable(condition: WeatherCondition): Int = when (condition) {
    WeatherCondition.CLEAR_DAY -> R.drawable.ic_weather_sunny
    WeatherCondition.CLEAR_NIGHT -> R.drawable.ic_weather_night
    WeatherCondition.PARTLY_CLOUDY -> R.drawable.ic_weather_partly_cloudy
    WeatherCondition.CLOUDY -> R.drawable.ic_weather_cloudy
    WeatherCondition.FOG -> R.drawable.ic_weather_fog
    WeatherCondition.RAIN -> R.drawable.ic_weather_rain
    WeatherCondition.SNOW -> R.drawable.ic_weather_snow
    WeatherCondition.STORM -> R.drawable.ic_weather_storm
}
