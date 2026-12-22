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
import androidx.glance.action.actionParametersOf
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
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import com.example.weathertimewidget.MainActivity
import com.example.weathertimewidget.R
import com.example.weathertimewidget.data.HabitItem
import com.example.weathertimewidget.data.HabitsStore
import com.example.weathertimewidget.data.HabitsWidgetState

private val PARAM_HABIT_ID = ActionParameters.Key<String>("habit_id")

class ToggleHabitAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[PARAM_HABIT_ID] ?: return
        HabitsStore.toggleHabit(context, id)
        HabitsWidget().updateAll(context)
    }
}

class ResetHabitsAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        HabitsStore.resetDay(context)
        HabitsWidget().updateAll(context)
    }
}

class HabitsWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = HabitsStore.read(context)
        provideContent {
            val state by HabitsStore.observe(context).collectAsState(initial = initial)
            HabitsWidgetContent(state)
        }
    }
}

@Composable
private fun HabitsWidgetContent(state: HabitsWidgetState) {
    val context = LocalContext.current
    val size = LocalSize.current
    val isDark = ViceGlassRenderer.isDarkTheme(context)
    val bgBitmap = ViceGlassRenderer.renderBackgroundForSize(
        sizeDp = size,
        opacity = state.glassOpacity,
        isDark = isDark,
        showPalmWatermark = state.showPalmWatermark
    )
    val progressBitmap = ViceGlassRenderer.renderProgressBar(state.progressRatio(), widthPx = 360, heightPx = 8)
    val launchIntent = Intent(context, MainActivity::class.java).apply {
        putExtra(MainActivity.EXTRA_INITIAL_TAB, MainActivity.TAB_HABITS)
    }

    val isShort = size.height < 96.dp
    val isNarrow = size.width < 200.dp
    val maxItems = when {
        isShort -> if (isNarrow) 1 else 2
        size.height >= 200.dp -> if (isNarrow) 5 else 8
        size.height >= 155.dp -> if (isNarrow) 4 else 6
        else -> if (isNarrow) 2 else 4
    }
    val displayed = state.items.take(maxItems)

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
                text = if (isNarrow) "HABITS" else "DAILY HABITS",
                style = TextStyle(
                    color = WeatherWidgetColors.accentCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = "${state.completedCount()}/${state.items.size}",
                style = TextStyle(
                    color = WeatherWidgetColors.accentPink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            if (!isNarrow) {
                Spacer(modifier = GlanceModifier.width(8.dp))
                Text(
                    text = "RESET",
                    style = TextStyle(
                        color = WeatherWidgetColors.mutedText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = GlanceModifier.clickable(actionRunCallback<ResetHabitsAction>())
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(5.dp))
        Image(
            provider = ImageProvider(progressBitmap),
            contentDescription = "Habit progress",
            modifier = GlanceModifier.fillMaxWidth().height(5.dp)
        )
        Spacer(modifier = GlanceModifier.height(7.dp))

        if (displayed.isEmpty()) {
            Text(
                text = "Tap to add habits",
                style = TextStyle(color = WeatherWidgetColors.mutedText, fontSize = 12.sp)
            )
        } else if (isNarrow) {
            displayed.forEachIndexed { idx, item ->
                if (idx > 0) Spacer(modifier = GlanceModifier.height(5.dp))
                HabitChip(item, GlanceModifier.fillMaxWidth())
            }
        } else {
            val rows = displayed.chunked(2)
            rows.forEachIndexed { rowIdx, pair ->
                if (rowIdx > 0) Spacer(modifier = GlanceModifier.height(6.dp))
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    HabitChip(pair[0], GlanceModifier.defaultWeight())
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    if (pair.size > 1) {
                        HabitChip(pair[1], GlanceModifier.defaultWeight())
                    } else {
                        Spacer(modifier = GlanceModifier.defaultWeight())
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitChip(item: HabitItem, modifier: GlanceModifier) {
    Row(
        modifier = modifier
            .background(ImageProvider(R.drawable.widget_pill_vice))
            .clickable(
                actionRunCallback<ToggleHabitAction>(
                    parameters = actionParametersOf(PARAM_HABIT_ID to item.id)
                )
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Text(
            text = if (item.done) "☑" else "☐",
            style = TextStyle(
                color = if (item.done) WeatherWidgetColors.accentPink else WeatherWidgetColors.accentCyan,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        Text(
            text = item.title,
            maxLines = 1,
            style = TextStyle(
                color = if (item.done) WeatherWidgetColors.mutedText else WeatherWidgetColors.primaryText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None
            )
        )
    }
}

class HabitsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HabitsWidget()
}
