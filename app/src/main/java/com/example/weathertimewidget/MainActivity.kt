package com.example.weathertimewidget

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import com.example.weathertimewidget.data.CalendarWidgetSettings
import com.example.weathertimewidget.data.CalendarWidgetStore
import com.example.weathertimewidget.data.HabitsStore
import com.example.weathertimewidget.data.HabitsWidgetState
import com.example.weathertimewidget.data.MediaWidgetState
import com.example.weathertimewidget.data.MediaWidgetStore
import com.example.weathertimewidget.data.SystemStatsSettings
import com.example.weathertimewidget.data.SystemStatsStore
import com.example.weathertimewidget.data.WeatherRepository
import com.example.weathertimewidget.data.WeatherState
import com.example.weathertimewidget.data.WeatherStore
import com.example.weathertimewidget.data.WeatherWorker
import com.example.weathertimewidget.service.MediaControlHelper
import com.example.weathertimewidget.widget.CalendarWidget
import com.example.weathertimewidget.widget.CalendarWidgetReceiver
import com.example.weathertimewidget.widget.HabitsWidget
import com.example.weathertimewidget.widget.HabitsWidgetReceiver
import com.example.weathertimewidget.widget.MediaWidget
import com.example.weathertimewidget.widget.MediaWidgetReceiver
import com.example.weathertimewidget.widget.SystemStatsWidget
import com.example.weathertimewidget.widget.SystemStatsWidgetReceiver
import com.example.weathertimewidget.widget.ViceGlassRenderer
import com.example.weathertimewidget.widget.WeatherTimeWidget
import com.example.weathertimewidget.widget.WeatherTimeWidgetReceiver
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var initialTabState by mutableIntStateOf(TAB_WEATHER)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initialTabState = intent?.getIntExtra(EXTRA_INITIAL_TAB, TAB_WEATHER) ?: TAB_WEATHER
        enableEdgeToEdge()
        setContent {
            val colors = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            MaterialTheme(colorScheme = colors) {
                ViceWidgetHubScreen(
                    selectedTab = initialTabState,
                    onSelectTab = { initialTabState = it }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        initialTabState = intent.getIntExtra(EXTRA_INITIAL_TAB, initialTabState)
    }

    companion object {
        const val EXTRA_INITIAL_TAB = "extra_initial_tab"
        const val TAB_WEATHER = 0
        const val TAB_STATS = 1
        const val TAB_MEDIA = 2
        const val TAB_HABITS = 3
        const val TAB_CALENDAR = 4
    }
}

@Composable
private fun ViceWidgetHubScreen(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val tabs = listOf("Weather", "Stats", "Media", "Habits", "Agenda")

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "My Widget Hub",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Each widget stores its own independent opacity, palm watermark, and data settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEachIndexed { index, label ->
                    FilterChip(
                        selected = selectedTab == index,
                        onClick = { onSelectTab(index) },
                        label = { Text(label) }
                    )
                }
            }

            when (selectedTab) {
                MainActivity.TAB_WEATHER -> WeatherConfigTab()
                MainActivity.TAB_STATS -> SystemStatsConfigTab()
                MainActivity.TAB_MEDIA -> MediaConfigTab()
                MainActivity.TAB_HABITS -> HabitsConfigTab()
                MainActivity.TAB_CALENDAR -> CalendarConfigTab()
            }
        }
    }
}

@Composable
private fun VicePreviewBackdrop(
    opacity: Float,
    showPalm: Boolean,
    title: String,
    subtitle: String,
    badge: String
) {
    val isDark = isSystemInDarkTheme()
    val previewBitmap = remember(opacity, isDark, showPalm) {
        ViceGlassRenderer.renderBackground(
            opacity = opacity,
            isDark = isDark,
            showPalmWatermark = showPalm
        ).asImageBitmap()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF2A1042),
                        Color(0xFF5A1859),
                        Color(0xFF1D1246),
                        Color(0xFF091D36)
                    )
                )
            )
            .padding(14.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            Image(
                bitmap = previewBitmap,
                contentDescription = "Widget glass preview",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFF9BD1),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF52EEFF),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun IndependentGlassControls(
    opacity: Float,
    showPalm: Boolean,
    onOpacityCommitted: (Float) -> Unit,
    onOpacityDragging: (Float) -> Unit,
    onTogglePalm: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Glass opacity", style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = "${(opacity * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = opacity,
                onValueChange = onOpacityDragging,
                valueRange = 0.15f..0.85f,
                onValueChangeFinished = { onOpacityCommitted(opacity) }
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Palm tree watermark", style = MaterialTheme.typography.bodyLarge)
            Switch(checked = showPalm, onCheckedChange = onTogglePalm)
        }
    }
}

@Composable
private fun WeatherConfigTab() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val stateFlow = remember(context) { WeatherStore.observe(context) }
    val state by stateFlow.collectAsState(initial = WeatherState())

    var cityInput by remember(state.locationName) { mutableStateOf(state.locationName) }
    var sliderOpacity by remember(state.glassOpacity) { mutableFloatStateOf(state.glassOpacity) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        VicePreviewBackdrop(
            opacity = sliderOpacity,
            showPalm = state.showPalmWatermark,
            badge = "${state.locationName.uppercase()} · 4×2",
            title = "${state.displayTemp()}${state.unitSymbol()} · ${state.condition.label}",
            subtitle = "H:${state.displayHigh()}° L:${state.displayLow()}° · Updated ${state.updatedAtText}"
        )

        IndependentGlassControls(
            opacity = sliderOpacity,
            showPalm = state.showPalmWatermark,
            onOpacityDragging = { sliderOpacity = it },
            onOpacityCommitted = { value ->
                scope.launch {
                    WeatherStore.setGlassOpacity(context, value)
                    WeatherTimeWidget().updateAll(context)
                    statusMessage = "Weather glass opacity saved"
                }
            },
            onTogglePalm = { show ->
                scope.launch {
                    WeatherStore.setShowPalmWatermark(context, show)
                    WeatherTimeWidget().updateAll(context)
                }
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Use Fahrenheit (°F)", style = MaterialTheme.typography.bodyLarge)
            Switch(
                checked = state.useFahrenheit,
                onCheckedChange = {
                    scope.launch {
                        WeatherStore.toggleUnit(context)
                        WeatherTimeWidget().updateAll(context)
                    }
                }
            )
        }

        OutlinedTextField(
            value = cityInput,
            onValueChange = { cityInput = it },
            label = { Text("City name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                enabled = !isSaving && cityInput.isNotBlank(),
                onClick = {
                    scope.launch {
                        isSaving = true
                        statusMessage = "Looking up city..."
                        val geo = WeatherRepository.geocodeCity(cityInput)
                        if (geo.isSuccess) {
                            val loc = geo.getOrThrow()
                            WeatherStore.updateLocation(context, loc.displayName, loc.latitude, loc.longitude)
                            val fresh = WeatherRepository.fetchWeather(WeatherStore.read(context))
                            if (fresh.isSuccess) {
                                WeatherStore.save(context, fresh.getOrThrow())
                                statusMessage = "Updated weather for ${loc.displayName}"
                            } else {
                                statusMessage = "City saved. Will refresh when online."
                            }
                            WeatherTimeWidget().updateAll(context)
                        } else {
                            statusMessage = "Could not find \"$cityInput\""
                        }
                        isSaving = false
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(if (isSaving) "Saving..." else "Save & Refresh")
            }

            OutlinedButton(
                onClick = {
                    WeatherWorker.enqueueNow(context)
                    statusMessage = "Weather refresh requested"
                }
            ) {
                Text("Refresh")
            }
        }

        Button(
            onClick = {
                scope.launch {
                    val ok = GlanceAppWidgetManager(context).requestPinGlanceAppWidget(
                        receiver = WeatherTimeWidgetReceiver::class.java
                    )
                    statusMessage = if (ok) "Place the 4×2 Weather widget on your home screen."
                    else "Long-press your home screen to add Weather & Time."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Add Weather & Time (4×2)")
        }

        statusMessage?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun SystemStatsConfigTab() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val flow = remember(context) { SystemStatsStore.observeSettings(context) }
    val settings by flow.collectAsState(initial = SystemStatsSettings())
    val snapshot = remember(context) { SystemStatsStore.readSnapshot(context) }

    var sliderOpacity by remember(settings.glassOpacity) { mutableFloatStateOf(settings.glassOpacity) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        VicePreviewBackdrop(
            opacity = sliderOpacity,
            showPalm = settings.showPalmWatermark,
            badge = "SYSTEM STATS · 2×2",
            title = "${snapshot.batteryPercent}% ${if (snapshot.isCharging) "Charging" else "Battery"}",
            subtitle = "RAM ${snapshot.ramLabel()} · Storage ${snapshot.storageUsedPercent}%"
        )

        IndependentGlassControls(
            opacity = sliderOpacity,
            showPalm = settings.showPalmWatermark,
            onOpacityDragging = { sliderOpacity = it },
            onOpacityCommitted = { value ->
                scope.launch {
                    SystemStatsStore.setGlassOpacity(context, value)
                    SystemStatsWidget().updateAll(context)
                    statusMessage = "Stats glass opacity saved"
                }
            },
            onTogglePalm = { show ->
                scope.launch {
                    SystemStatsStore.setShowPalm(context, show)
                    SystemStatsWidget().updateAll(context)
                }
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Show storage pill", style = MaterialTheme.typography.bodyLarge)
            Switch(
                checked = settings.showStorage,
                onCheckedChange = { show ->
                    scope.launch {
                        SystemStatsStore.setShowStorage(context, show)
                        SystemStatsWidget().updateAll(context)
                    }
                }
            )
        }

        Button(
            onClick = {
                scope.launch {
                    val ok = GlanceAppWidgetManager(context).requestPinGlanceAppWidget(
                        receiver = SystemStatsWidgetReceiver::class.java
                    )
                    statusMessage = if (ok) "Place the 2×2 System Stats widget on your home screen."
                    else "Long-press your home screen to add System & Battery."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Add System & Battery (2×2)")
        }

        statusMessage?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun MediaConfigTab() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val flow = remember(context) { MediaWidgetStore.observe(context) }
    val state by flow.collectAsState(initial = MediaWidgetState())

    var sliderOpacity by remember(state.glassOpacity) { mutableFloatStateOf(state.glassOpacity) }
    var titleInput by remember(state.title) { mutableStateOf(state.title) }
    var artistInput by remember(state.artist) { mutableStateOf(state.artist) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        VicePreviewBackdrop(
            opacity = sliderOpacity,
            showPalm = state.showPalmWatermark,
            badge = "VICE RADIO · 4×2",
            title = state.title,
            subtitle = "${state.artist} · ${if (state.isPlaying) "Playing" else "Paused"}"
        )

        IndependentGlassControls(
            opacity = sliderOpacity,
            showPalm = state.showPalmWatermark,
            onOpacityDragging = { sliderOpacity = it },
            onOpacityCommitted = { value ->
                scope.launch {
                    MediaWidgetStore.setGlassOpacity(context, value)
                    MediaWidget().updateAll(context)
                    statusMessage = "Media glass opacity saved"
                }
            },
            onTogglePalm = { show ->
                scope.launch {
                    MediaWidgetStore.setShowPalm(context, show)
                    MediaWidget().updateAll(context)
                }
            }
        )

        OutlinedTextField(
            value = titleInput,
            onValueChange = { titleInput = it },
            label = { Text("Deck title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = artistInput,
            onValueChange = { artistInput = it },
            label = { Text("Station / subtitle") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    scope.launch {
                        MediaWidgetStore.updatePlayback(
                            context = context,
                            title = titleInput.trim().ifEmpty { "Midnight Ocean Drive" },
                            artist = artistInput.trim().ifEmpty { "Vice Radio FM" },
                            sourceApp = "Vice Deck",
                            isPlaying = MediaControlHelper.isMusicActive(context),
                            hasActiveSession = false
                        )
                        MediaWidget().updateAll(context)
                        statusMessage = "Deck labels updated"
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Save Labels")
            }

            OutlinedButton(
                onClick = {
                    scope.launch {
                        MediaControlHelper.sendCommand(context, MediaControlHelper.Command.PLAY_PAUSE)
                        statusMessage = "Sent Play/Pause key"
                    }
                }
            ) {
                Text("Play / Pause")
            }
        }

        Text(
            text = "Controls use standard Android media keys (no notification access needed) so Play Protect allows installation.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Button(
            onClick = {
                scope.launch {
                    val ok = GlanceAppWidgetManager(context).requestPinGlanceAppWidget(
                        receiver = MediaWidgetReceiver::class.java
                    )
                    statusMessage = if (ok) "Place the 4×2 Media widget on your home screen."
                    else "Long-press your home screen to add Vice Media Deck."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Add Vice Media Deck (4×2)")
        }

        statusMessage?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun HabitsConfigTab() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val flow = remember(context) { HabitsStore.observe(context) }
    val state by flow.collectAsState(initial = HabitsWidgetState())

    var sliderOpacity by remember(state.glassOpacity) { mutableFloatStateOf(state.glassOpacity) }
    var newHabit by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        VicePreviewBackdrop(
            opacity = sliderOpacity,
            showPalm = state.showPalmWatermark,
            badge = "DAILY HABITS · 4×2",
            title = "${state.completedCount()} of ${state.items.size} completed",
            subtitle = state.items.take(2).joinToString(" · ") { it.title }.ifBlank { "Add habits below" }
        )

        IndependentGlassControls(
            opacity = sliderOpacity,
            showPalm = state.showPalmWatermark,
            onOpacityDragging = { sliderOpacity = it },
            onOpacityCommitted = { value ->
                scope.launch {
                    HabitsStore.setGlassOpacity(context, value)
                    HabitsWidget().updateAll(context)
                    statusMessage = "Habits glass opacity saved"
                }
            },
            onTogglePalm = { show ->
                scope.launch {
                    HabitsStore.setShowPalm(context, show)
                    HabitsWidget().updateAll(context)
                }
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = newHabit,
                onValueChange = { newHabit = it },
                label = { Text("New habit") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                enabled = newHabit.isNotBlank(),
                onClick = {
                    scope.launch {
                        HabitsStore.addHabit(context, newHabit)
                        newHabit = ""
                        HabitsWidget().updateAll(context)
                    }
                }
            ) {
                Text("Add")
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            state.items.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = (if (item.done) "☑ " else "☐ ") + item.title,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            scope.launch {
                                HabitsStore.removeHabit(context, item.id)
                                HabitsWidget().updateAll(context)
                            }
                        }
                    ) {
                        Text("Remove")
                    }
                }
            }
        }

        OutlinedButton(
            onClick = {
                scope.launch {
                    HabitsStore.resetDay(context)
                    HabitsWidget().updateAll(context)
                    statusMessage = "All habits reset for today"
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Reset Today's Checkmarks")
        }

        Button(
            onClick = {
                scope.launch {
                    val ok = GlanceAppWidgetManager(context).requestPinGlanceAppWidget(
                        receiver = HabitsWidgetReceiver::class.java
                    )
                    statusMessage = if (ok) "Place the 4×2 Habits widget on your home screen."
                    else "Long-press your home screen to add Daily Habits."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Add Daily Habits (4×2)")
        }

        statusMessage?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun CalendarConfigTab() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val flow = remember(context) { CalendarWidgetStore.observeSettings(context) }
    val settings by flow.collectAsState(initial = CalendarWidgetSettings())

    var hasPermission by remember { mutableStateOf(CalendarWidgetStore.hasPermission(context)) }
    var sliderOpacity by remember(settings.glassOpacity) { mutableFloatStateOf(settings.glassOpacity) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        scope.launch {
            CalendarWidget().updateAll(context)
            statusMessage = if (granted) "Calendar connected" else "Showing sample agenda"
        }
    }

    val previewEvents = remember(hasPermission, settings.maxEvents) {
        CalendarWidgetStore.readUpcomingEvents(context, settings.maxEvents)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        VicePreviewBackdrop(
            opacity = sliderOpacity,
            showPalm = settings.showPalmWatermark,
            badge = if (hasPermission) "NEXT AGENDA · 4×2" else "SAMPLE AGENDA · 4×2",
            title = previewEvents.firstOrNull()?.title ?: "No upcoming events",
            subtitle = previewEvents.firstOrNull()?.let { "${it.timeLabel} · ${it.relativeLabel}" } ?: "Next 7 days clear"
        )

        IndependentGlassControls(
            opacity = sliderOpacity,
            showPalm = settings.showPalmWatermark,
            onOpacityDragging = { sliderOpacity = it },
            onOpacityCommitted = { value ->
                scope.launch {
                    CalendarWidgetStore.setGlassOpacity(context, value)
                    CalendarWidget().updateAll(context)
                    statusMessage = "Calendar glass opacity saved"
                }
            },
            onTogglePalm = { show ->
                scope.launch {
                    CalendarWidgetStore.setShowPalm(context, show)
                    CalendarWidget().updateAll(context)
                }
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Visible events: ${settings.maxEvents}", style = MaterialTheme.typography.bodyLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1, 2, 3).forEach { count ->
                    FilterChip(
                        selected = settings.maxEvents == count,
                        onClick = {
                            scope.launch {
                                CalendarWidgetStore.setMaxEvents(context, count)
                                CalendarWidget().updateAll(context)
                            }
                        },
                        label = { Text("$count") }
                    )
                }
            }
        }

        if (!hasPermission) {
            OutlinedButton(
                onClick = { permissionLauncher.launch(Manifest.permission.READ_CALENDAR) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Connect Device Calendar")
            }
        } else {
            OutlinedButton(
                onClick = {
                    scope.launch {
                        CalendarWidget().updateAll(context)
                        statusMessage = "Agenda refreshed"
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Refresh Agenda")
            }
        }

        Button(
            onClick = {
                scope.launch {
                    val ok = GlanceAppWidgetManager(context).requestPinGlanceAppWidget(
                        receiver = CalendarWidgetReceiver::class.java
                    )
                    statusMessage = if (ok) "Place the 4×2 Agenda widget on your home screen."
                    else "Long-press your home screen to add Next Agenda."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Add Next Agenda (4×2)")
        }

        Spacer(modifier = Modifier.height(2.dp))
        statusMessage?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}
