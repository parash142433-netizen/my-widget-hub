package com.example.weathertimewidget.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.unit.DpSize
import androidx.core.graphics.PathParser
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Stateless renderer for the shared GTA VI Vice City transparent glass aesthetic.
 * Uses the widget's exact DpSize so rounded corners, neon rim thickness, and the
 * palm watermark never stretch or distort when resized on the home screen.
 */
object ViceGlassRenderer {
    const val WIDE_WIDTH_PX = 500
    const val WIDE_HEIGHT_PX = 220
    const val SQUARE_SIZE_PX = 260
    private const val MAX_BITMAP_EDGE_PX = 540f
    private const val MIN_BITMAP_EDGE_PX = 96
    private const val CORNER_RADIUS_DP = 24f
    private const val STROKE_PX = 2.6f

    private val PALM_PATHS = listOf(
        "M52,120 C54,94 58,72 66,52 C67,49 71,50 70,53 C64,73 61,95 60,120 Z",
        "M68,52 C52,38 34,36 20,44 C34,42 49,46 61,57 Z",
        "M68,52 C46,48 28,56 18,70 C32,62 47,59 63,63 Z",
        "M69,50 C81,32 97,26 113,30 C98,33 85,41 77,55 Z",
        "M70,53 C88,47 105,53 116,65 C102,59 87,58 73,65 Z",
        "M68,50 C66,32 74,16 88,6 C81,19 78,34 80,50 Z"
    )

    fun isDarkTheme(context: Context): Boolean {
        val uiMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return uiMode == Configuration.UI_MODE_NIGHT_YES
    }

    /**
     * Renders a proportional glass background matching the live widget [sizeDp],
     * capped at [MAX_BITMAP_EDGE_PX] so even very large widgets stay compact for IPC.
     */
    fun renderBackgroundForSize(
        sizeDp: DpSize,
        opacity: Float,
        isDark: Boolean,
        showPalmWatermark: Boolean
    ): Bitmap {
        val wDp = sizeDp.width.value.takeIf { it.isFinite() && it > 1f } ?: 280f
        val hDp = sizeDp.height.value.takeIf { it.isFinite() && it > 1f } ?: 130f
        val scale = MAX_BITMAP_EDGE_PX / max(wDp, hDp)
        val widthPx = (wDp * scale).roundToInt().coerceAtLeast(MIN_BITMAP_EDGE_PX)
        val heightPx = (hDp * scale).roundToInt().coerceAtLeast(MIN_BITMAP_EDGE_PX)
        val cornerPx = (CORNER_RADIUS_DP * scale).coerceIn(18f, min(widthPx, heightPx) * 0.32f)
        val palmScale = (min(widthPx, heightPx) * 0.80f) / 120f

        return renderBackground(
            opacity = opacity,
            isDark = isDark,
            showPalmWatermark = showPalmWatermark,
            widthPx = widthPx,
            heightPx = heightPx,
            cornerRadiusPx = cornerPx,
            palmScale = palmScale
        )
    }

    fun renderBackground(
        opacity: Float,
        isDark: Boolean,
        showPalmWatermark: Boolean,
        widthPx: Int = WIDE_WIDTH_PX,
        heightPx: Int = WIDE_HEIGHT_PX,
        cornerRadiusPx: Float = 36f,
        palmScale: Float = 1.55f
    ): Bitmap {
        val clamped = opacity.coerceIn(0.15f, 0.85f)
        val alphaMain = (clamped * 255f).roundToInt().coerceIn(0, 255)
        val alphaMid = ((clamped - 0.08f).coerceAtLeast(0.10f) * 255f).roundToInt().coerceIn(0, 255)

        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val inset = STROKE_PX / 2f
        val rect = RectF(inset, inset, widthPx - inset, heightPx - inset)
        val clipPath = Path().apply {
            addRoundRect(rect, cornerRadiusPx, cornerRadiusPx, Path.Direction.CW)
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = if (isDark) {
                LinearGradient(
                    0f, 0f, widthPx.toFloat(), heightPx.toFloat(),
                    intArrayOf(
                        Color.argb(alphaMain, 24, 11, 42),
                        Color.argb(alphaMid, 13, 18, 44),
                        Color.argb(alphaMain, 8, 22, 42)
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            } else {
                LinearGradient(
                    0f, 0f, widthPx.toFloat(), heightPx.toFloat(),
                    intArrayOf(
                        Color.argb(alphaMain, 255, 220, 242),
                        Color.argb(alphaMid, 215, 240, 255),
                        Color.argb(alphaMain, 255, 212, 235)
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        }
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, fillPaint)

        if (showPalmWatermark) {
            canvas.save()
            canvas.clipPath(clipPath)
            val tx = widthPx - 120f * palmScale + 12f
            val ty = heightPx - 120f * palmScale + 18f
            canvas.translate(tx, ty)
            canvas.scale(palmScale, palmScale)

            val palmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = if (isDark) {
                    Color.argb(52, 255, 155, 209)
                } else {
                    Color.argb(58, 255, 255, 255)
                }
            }
            PALM_PATHS.forEach { d ->
                val path = runCatching { PathParser.createPathFromPathData(d) }.getOrNull()
                if (path != null) {
                    canvas.drawPath(path, palmPaint)
                }
            }
            canvas.restore()
        }

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = STROKE_PX
            shader = LinearGradient(
                0f, 0f, widthPx.toFloat(), heightPx.toFloat(),
                if (isDark) {
                    intArrayOf(
                        Color.argb(200, 255, 78, 166),
                        Color.argb(120, 145, 70, 255),
                        Color.argb(190, 0, 229, 255)
                    )
                } else {
                    intArrayOf(
                        Color.argb(210, 255, 255, 255),
                        Color.argb(145, 255, 160, 210),
                        Color.argb(195, 140, 240, 255)
                    )
                },
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, borderPaint)

        return bitmap
    }

    fun renderProgressBar(
        progress: Float,
        widthPx: Int = 280,
        heightPx: Int = 12
    ): Bitmap {
        val clamped = progress.coerceIn(0f, 1f)
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val r = heightPx / 2f

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(46, 255, 255, 255)
        }
        canvas.drawRoundRect(RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()), r, r, trackPaint)

        if (clamped > 0f) {
            val fillWidth = (widthPx * clamped).coerceAtLeast(heightPx.toFloat())
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, widthPx.toFloat(), 0f,
                    intArrayOf(
                        Color.rgb(255, 154, 60),
                        Color.rgb(255, 46, 147),
                        Color.rgb(0, 229, 255)
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(RectF(0f, 0f, fillWidth, heightPx.toFloat()), r, r, fillPaint)
        }

        return bitmap
    }
}
