package com.example.core

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import android.view.ViewConfiguration
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class DeviceTelemetry(
    val brand: String,
    val model: String,
    val androidVersion: String,
    val widthPx: Int,
    val heightPx: Int,
    val densityDpi: Int,
    val density: Float,
    val refreshRateHz: Int,
    val screenInchesApprox: Float,
    val touchSlopPx: Int,
    val aspectRatioLabel: String,
) {
    val displayTitle: String
        get() {
            val cleanBrand = brand.replaceFirstChar { it.uppercase() }
            return if (model.startsWith(brand, ignoreCase = true)) {
                model
            } else {
                "$cleanBrand $model"
            }
        }
}

fun readDeviceTelemetry(context: Context): DeviceTelemetry {
    val displayManager = context.getSystemService(DisplayManager::class.java)
    val defaultDisplay = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
    val metrics = context.resources.displayMetrics

    val widthPx = metrics.widthPixels.coerceAtLeast(1)
    val heightPx = metrics.heightPixels.coerceAtLeast(1)
    val densityDpi = metrics.densityDpi.coerceAtLeast(160)
    val density = metrics.density.coerceAtLeast(1f)
    val refreshRateHz = defaultDisplay?.refreshRate?.roundToInt()?.coerceAtLeast(60) ?: 60

    val xInches = widthPx / metrics.xdpi.coerceAtLeast(160f)
    val yInches = heightPx / metrics.ydpi.coerceAtLeast(160f)
    val diagInches = sqrt(xInches * xInches + yInches * yInches)

    val maxSide = maxOf(widthPx, heightPx).toFloat()
    val minSide = minOf(widthPx, heightPx).toFloat()
    val ratio = maxSide / minSide
    val aspectRatioLabel = when {
        ratio >= 2.15f -> "20:9 Ultra"
        ratio >= 1.95f -> "19.5:9 Full"
        ratio >= 1.72f -> "16:9 Padrão"
        else -> "Compacto"
    }

    val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    return DeviceTelemetry(
        brand = Build.MANUFACTURER ?: "Android",
        model = Build.MODEL ?: "Dispositivo",
        androidVersion = Build.VERSION.RELEASE ?: "14",
        widthPx = widthPx,
        heightPx = heightPx,
        densityDpi = densityDpi,
        density = density,
        refreshRateHz = refreshRateHz,
        screenInchesApprox = ((diagInches * 10f).roundToInt() / 10f),
        touchSlopPx = touchSlop,
        aspectRatioLabel = aspectRatioLabel,
    )
}
