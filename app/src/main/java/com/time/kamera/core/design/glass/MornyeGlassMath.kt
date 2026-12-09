package com.time.kamera.core.design.glass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class MornyeGlassLevel {
    FLAT,
    FROSTED,
    LIQUID,
}

enum class MornyeGlassPreset(
    val darkOpacity: Float,
    val lightOpacity: Float,
) {
    NAVIGATION(darkOpacity = 0.36f, lightOpacity = 0.49f),
    CHROME(darkOpacity = 0.60f, lightOpacity = 0.70f),
    ;

    fun opacity(isDark: Boolean): Float = if (isDark) darkOpacity else lightOpacity
}

@Immutable
data class MornyeGlassConfig(
    val clarity: Float = DEFAULT_CLARITY,
    val outlines: Boolean = true,
    val level: MornyeGlassLevel = MornyeGlassLevel.LIQUID,
    val liquidShaderEnabled: Boolean = true,
) {
    val clampedClarity: Float
        get() = clarity.coerceIn(0f, 1f)

    companion object {
        const val DEFAULT_CLARITY = 0.75f
    }
}

@Immutable
data class RgbaColor(
    val red: Float,
    val green: Float,
    val blue: Float,
    val alpha: Float,
) {
    fun toComposeColor(): Color =
        Color(
            red = red.coerceIn(0f, 1f),
            green = green.coerceIn(0f, 1f),
            blue = blue.coerceIn(0f, 1f),
            alpha = alpha.coerceIn(0f, 1f),
        )
}

object MornyeGlassMath {
    private val darkTintSource = RgbaColor(red = 44f / 255f, green = 44f / 255f, blue = 46f / 255f, alpha = 1f)
    private val lightTintSource = RgbaColor(red = 1f, green = 1f, blue = 1f, alpha = 1f)
    private val darkSolidSurface = RgbaColor(red = 28f / 255f, green = 28f / 255f, blue = 30f / 255f, alpha = 1f)
    private val lightSolidSurface = RgbaColor(red = 1f, green = 1f, blue = 1f, alpha = 1f)
    private val blackBackdrop = RgbaColor(red = 0f, green = 0f, blue = 0f, alpha = 0.35f)

    fun computeTintStrength(clarity: Float): Float {
        val c = clarity.coerceIn(0f, 1f)
        val inverse = 1f - c
        return inverse * inverse
    }

    fun computeBlurRadiusDp(
        level: MornyeGlassLevel,
        clarity: Float,
    ): Float {
        val c = clarity.coerceIn(0f, 1f)
        return when (level) {
            MornyeGlassLevel.FLAT -> 0f
            MornyeGlassLevel.FROSTED -> if (c > 0.5f) 3f else 0f
            MornyeGlassLevel.LIQUID ->
                when {
                    c <= 0.2f -> 0f
                    c >= 0.9f -> 2f
                    c >= 0.6f -> 6f
                    else -> 16f
                }
        }
    }

    fun computeBlurRadius(
        level: MornyeGlassLevel,
        clarity: Float,
    ): Dp = computeBlurRadiusDp(level, clarity).dp

    fun computeFillRgba(
        isDark: Boolean,
        clarity: Float,
        level: MornyeGlassLevel,
        strong: Boolean = false,
        tintOpacity: Float? = null,
    ): RgbaColor {
        val solidSurface = if (isDark) darkSolidSurface else lightSolidSurface
        if (level == MornyeGlassLevel.FLAT) {
            return solidSurface
        }
        val baseOpacity = (tintOpacity ?: if (strong) 0.80f else 0.60f).coerceIn(0f, 1f)
        val glassBase =
            if (isDark) {
                val fg = darkTintSource.copy(alpha = (baseOpacity * 0.82f).coerceIn(0f, 1f))
                compositeOver(foreground = fg, background = blackBackdrop)
            } else {
                val lightAlpha = (baseOpacity * 0.88f).coerceIn(0.5f, 1f)
                lightTintSource.copy(alpha = lightAlpha)
            }
        val tintStrength = computeTintStrength(clarity)
        return lerpRgba(start = glassBase, end = solidSurface, fraction = tintStrength)
    }

    fun computeFillColor(
        isDark: Boolean,
        clarity: Float,
        level: MornyeGlassLevel,
        strong: Boolean = false,
        tintOpacity: Float? = null,
    ): Color =
        computeFillRgba(
            isDark = isDark,
            clarity = clarity,
            level = level,
            strong = strong,
            tintOpacity = tintOpacity,
        ).toComposeColor()

    fun compositeOver(
        foreground: RgbaColor,
        background: RgbaColor,
    ): RgbaColor {
        val outAlpha = foreground.alpha + background.alpha * (1f - foreground.alpha)
        if (outAlpha <= 0f) {
            return RgbaColor(0f, 0f, 0f, 0f)
        }
        val invFg = 1f - foreground.alpha
        val r = (foreground.red * foreground.alpha + background.red * background.alpha * invFg) / outAlpha
        val g = (foreground.green * foreground.alpha + background.green * background.alpha * invFg) / outAlpha
        val b = (foreground.blue * foreground.alpha + background.blue * background.alpha * invFg) / outAlpha
        return RgbaColor(
            red = r.coerceIn(0f, 1f),
            green = g.coerceIn(0f, 1f),
            blue = b.coerceIn(0f, 1f),
            alpha = outAlpha.coerceIn(0f, 1f),
        )
    }

    fun lerpRgba(
        start: RgbaColor,
        end: RgbaColor,
        fraction: Float,
    ): RgbaColor {
        val t = fraction.coerceIn(0f, 1f)
        return RgbaColor(
            red = start.red + (end.red - start.red) * t,
            green = start.green + (end.green - start.green) * t,
            blue = start.blue + (end.blue - start.blue) * t,
            alpha = start.alpha + (end.alpha - start.alpha) * t,
        )
    }
}
