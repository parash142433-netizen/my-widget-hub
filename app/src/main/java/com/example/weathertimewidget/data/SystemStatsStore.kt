package com.example.weathertimewidget.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.systemStatsDataStore by preferencesDataStore(name = "system_stats_prefs")

data class SystemStatsSettings(
    val glassOpacity: Float = 0.48f,
    val showPalmWatermark: Boolean = true,
    val showStorage: Boolean = true
)

data class SystemStatsSnapshot(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val ramUsedGb: Float,
    val ramTotalGb: Float,
    val storageUsedPercent: Int
) {
    fun ramLabel(): String =
        String.format(Locale.getDefault(), "%.1f/%.0fG", ramUsedGb, ramTotalGb)
}

object SystemStatsStore {
    private val KEY_OPACITY = floatPreferencesKey("glass_opacity")
    private val KEY_PALM = booleanPreferencesKey("show_palm_watermark")
    private val KEY_SHOW_STORAGE = booleanPreferencesKey("show_storage")

    fun observeSettings(context: Context): Flow<SystemStatsSettings> =
        context.applicationContext.systemStatsDataStore.data.map(::fromPrefs)

    suspend fun readSettings(context: Context): SystemStatsSettings =
        fromPrefs(context.applicationContext.systemStatsDataStore.data.first())

    suspend fun setGlassOpacity(context: Context, value: Float) {
        context.applicationContext.systemStatsDataStore.edit {
            it[KEY_OPACITY] = value.coerceIn(0.15f, 0.85f)
        }
    }

    suspend fun setShowPalm(context: Context, show: Boolean) {
        context.applicationContext.systemStatsDataStore.edit { it[KEY_PALM] = show }
    }

    suspend fun setShowStorage(context: Context, show: Boolean) {
        context.applicationContext.systemStatsDataStore.edit { it[KEY_SHOW_STORAGE] = show }
    }

    fun readSnapshot(context: Context): SystemStatsSnapshot {
        val app = context.applicationContext
        val batteryIntent = app.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100f / scale).roundToInt() else 82
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val am = app.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalGb = if (memInfo.totalMem > 0L) memInfo.totalMem / (1024f * 1024f * 1024f) else 8f
        val availGb = memInfo.availMem / (1024f * 1024f * 1024f)
        val usedGb = (totalGb - availGb).coerceAtLeast(0f)

        val storagePct = runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes.toDouble()
            val avail = stat.availableBytes.toDouble()
            if (total > 0.0) (((total - avail) / total) * 100.0).roundToInt() else 64
        }.getOrDefault(64)

        return SystemStatsSnapshot(
            batteryPercent = batteryPct.coerceIn(0, 100),
            isCharging = charging,
            ramUsedGb = usedGb,
            ramTotalGb = totalGb,
            storageUsedPercent = storagePct.coerceIn(0, 100)
        )
    }

    private fun fromPrefs(prefs: Preferences) = SystemStatsSettings(
        glassOpacity = (prefs[KEY_OPACITY] ?: 0.48f).coerceIn(0.15f, 0.85f),
        showPalmWatermark = prefs[KEY_PALM] ?: true,
        showStorage = prefs[KEY_SHOW_STORAGE] ?: true
    )
}
