package com.example.weathertimewidget.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll
import com.example.weathertimewidget.data.WeatherStore
import com.example.weathertimewidget.data.WeatherWorker

class RefreshWeatherAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        WeatherStore.setRefreshing(context, true)
        WeatherTimeWidget().updateAll(context)
        WeatherWorker.enqueueNow(context)
    }
}

class ToggleUnitAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        WeatherStore.toggleUnit(context)
        WeatherTimeWidget().updateAll(context)
    }
}
