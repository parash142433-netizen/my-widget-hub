package com.example.weathertimewidget.widget

import androidx.compose.ui.graphics.Color
import androidx.glance.color.ColorProvider

object WeatherWidgetColors {
    val primaryText = ColorProvider(
        day = Color(0xFFFFFFFF),
        night = Color(0xFFFBF7FF)
    )
    val mutedText = ColorProvider(
        day = Color(0xDCF6F2FF),
        night = Color(0xC7F3E4FF)
    )
    val accentPink = ColorProvider(
        day = Color(0xFFFFD1E8),
        night = Color(0xFFFF6CB5)
    )
    val accentCyan = ColorProvider(
        day = Color(0xFFB8F9FF),
        night = Color(0xFF52EEFF)
    )
}
