package com.time.kamera.feature.photo.logic

import com.time.kamera.core.camera.capabilities.ZoomLensChip
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt

object ZoomRampMath {
    private const val CHIP_MATCH_TOLERANCE = 0.08f

    fun applyPinchScale(
        currentZoom: Float,
        scaleFactor: Float,
        minZoom: Float,
        maxZoom: Float,
        damping: Float = 1.0f,
    ): Float {
        val safeMin = minZoom.coerceAtLeast(0.1f)
        val safeMax = maxZoom.coerceAtLeast(safeMin)
        val safeScale = scaleFactor.coerceIn(0.5f, 2.0f)
        val dampedScale = 1f + (safeScale - 1f) * damping.coerceIn(0.2f, 1.5f)
        return (currentZoom * dampedScale).coerceIn(safeMin, safeMax)
    }

    fun zoomToDialProgress(
        zoomRatio: Float,
        minZoom: Float,
        maxZoom: Float,
    ): Float {
        val safeMin = minZoom.coerceAtLeast(0.1f)
        val safeMax = maxZoom.coerceAtLeast(safeMin)
        if (safeMax <= safeMin) return 0f
        val clamped = zoomRatio.coerceIn(safeMin, safeMax)
        val progress = (ln(clamped / safeMin) / ln(safeMax / safeMin)).toFloat()
        return progress.coerceIn(0f, 1f)
    }

    fun dialProgressToZoom(
        progress: Float,
        minZoom: Float,
        maxZoom: Float,
    ): Float {
        val safeMin = minZoom.coerceAtLeast(0.1f)
        val safeMax = maxZoom.coerceAtLeast(safeMin)
        if (safeMax <= safeMin) return safeMin
        val p = progress.coerceIn(0f, 1f)
        val ratio = safeMin * exp(p * ln(safeMax / safeMin))
        return ratio.toFloat().coerceIn(safeMin, safeMax)
    }

    fun findActiveChipIndex(
        currentZoom: Float,
        chips: List<ZoomLensChip>,
    ): Int {
        if (chips.isEmpty()) return -1
        var activeIndex = 0
        for (i in chips.indices) {
            if (currentZoom + CHIP_MATCH_TOLERANCE >= chips[i].zoomRatio) {
                activeIndex = i
            }
        }
        return activeIndex
    }

    fun formatActiveZoomLabel(zoomRatio: Float): String {
        val roundedTenth = (zoomRatio * 10f).roundToInt() / 10f
        return when {
            roundedTenth < 1f -> String.format(Locale.US, "%.1fx", roundedTenth)
            roundedTenth >= 10f -> "${roundedTenth.roundToInt()}x"
            abs(roundedTenth - roundedTenth.roundToInt()) < 0.05f -> "${roundedTenth.roundToInt()}x"
            else -> String.format(Locale.US, "%.1fx", roundedTenth)
        }
    }

    fun formatInactiveChipLabel(chip: ZoomLensChip): String {
        val roundedTenth = (chip.zoomRatio * 10f).roundToInt() / 10f
        return when {
            roundedTenth < 1f -> String.format(Locale.US, ".%d", (roundedTenth * 10f).roundToInt())
            abs(roundedTenth - roundedTenth.roundToInt()) < 0.05f -> "${roundedTenth.roundToInt()}"
            else -> String.format(Locale.US, "%.1f", roundedTenth)
        }
    }
}
