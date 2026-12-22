# Keep Glance widget receivers, workers, services, and ActionCallbacks intact under R8
-keep class com.example.weathertimewidget.widget.** { *; }
-keep class com.example.weathertimewidget.data.WeatherWorker { *; }
-keep class com.example.weathertimewidget.service.** { *; }
-keep class com.example.weathertimewidget.MainActivity { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }
-keep class * implements androidx.glance.appwidget.action.ActionCallback { *; }
-keep class * extends androidx.work.CoroutineWorker { *; }
-keep class * extends android.service.notification.NotificationListenerService { *; }
-dontwarn java.lang.invoke.**
