package com.example.weathertimewidget.data

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.weathertimewidget.widget.WeatherTimeWidget
import java.util.concurrent.TimeUnit

class WeatherWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val current = WeatherStore.read(context)
        WeatherStore.setRefreshing(context, true)
        WeatherTimeWidget().updateAll(context)

        val fetched = WeatherRepository.fetchWeather(current)
        return if (fetched.isSuccess) {
            WeatherStore.save(context, fetched.getOrThrow())
            WeatherTimeWidget().updateAll(context)
            Result.success()
        } else {
            WeatherStore.setRefreshing(context, false)
            WeatherTimeWidget().updateAll(context)
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_PERIODIC_WORK = "weather_widget_periodic_refresh"
        private const val UNIQUE_ONE_TIME_WORK = "weather_widget_immediate_refresh"

        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<WeatherWorker>(
                30, TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun enqueueNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<WeatherWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_ONE_TIME_WORK,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        fun cancelPeriodic(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_PERIODIC_WORK)
        }
    }
}
