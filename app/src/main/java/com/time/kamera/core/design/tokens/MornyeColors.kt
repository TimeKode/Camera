package com.time.kamera.core.design.tokens

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.time.kamera.R
import kotlin.math.pow

enum class MornyeAccent(
    val darkHex: Long,
    val lightHex: Long,
    @param:StringRes val labelRes: Int,
) {
    RED(0xFFFF453AL, 0xFFCC2E33L, R.string.accent_red),
    ORANGE(0xFFFF9F0AL, 0xFFC93400L, R.string.accent_orange),
    GREEN(0xFF30D158L, 0xFF24863DL, R.string.accent_green),
    TEAL(0xFF64D2FFL, 0xFF0071A4L, R.string.accent_teal),
    BLUE(0xFF0A84FFL, 0xFF0071E3L, R.string.accent_blue),
    PURPLE(0xFFBF5AF2L, 0xFF8944ABL, R.string.accent_purple),
    PINK(0xFFFF375FL, 0xFFD30F45L, R.string.accent_pink),
    YELLOW(0xFFFFD60AL, 0xFFFFD60AL, R.string.accent_yellow),
    ;

    fun color(isDark: Boolean): Color = Color(if (isDark) darkHex else lightHex)

    companion object {
        val ThemeAccents: List<MornyeAccent> =
            listOf(RED, ORANGE, GREEN, TEAL, BLUE, PURPLE, PINK)
    }
}

@Immutable
data class MornyeColorTokens(
    val isDark: Boolean,
    val page: Color,
    val groupedSurface: Color,
    val elevated: Color,
    val highest: Color,
    val separator: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val settingsPageBackground: Color,
    val settingsGroup: Color,
    val controlFill: Color,
    val accent: Color,
    val onAccent: Color,
    val cameraAccent: Color,
    val onCameraAccent: Color,
)

object MornyeColorMath {
    private const val LUMINANCE_THRESHOLD = 0.179

    fun relativeLuminance(argb: Long): Double {
        val red = ((argb shr 16) and 0xFF) / 255.0
        val green = ((argb shr 8) and 0xFF) / 255.0
        val blue = (argb and 0xFF) / 255.0
        return 0.2126 * linearize(red) + 0.7152 * linearize(green) + 0.0722 * linearize(blue)
    }

    fun onAccentIsWhite(accentArgb: Long): Boolean = relativeLuminance(accentArgb) < LUMINANCE_THRESHOLD

    fun onAccentColor(accentArgb: Long): Color = if (onAccentIsWhite(accentArgb)) Color.White else Color.Black

    private fun linearize(channel: Double): Double =
        if (channel <= 0.03928) {
            channel / 12.92
        } else {
            ((channel + 0.055) / 1.055).pow(2.4)
        }
}

fun mornyeColors(
    isDark: Boolean,
    accent: MornyeAccent = MornyeAccent.BLUE,
): MornyeColorTokens {
    val accentHex = if (isDark) accent.darkHex else accent.lightHex
    val cameraAccentHex = MornyeAccent.YELLOW.darkHex
    val primaryText = if (isDark) Color.White else Color.Black
    return if (isDark) {
        MornyeColorTokens(
            isDark = true,
            page = Color(0xFF000000L),
            groupedSurface = Color(0xFF1C1C1EL),
            elevated = Color(0xFF2C2C2EL),
            highest = Color(0xFF3A3A3CL),
            separator = Color(0xFF38383AL),
            primaryText = primaryText,
            secondaryText = Color(0xFF98989FL),
            settingsPageBackground = Color(0xFF000000L),
            settingsGroup = Color(0xFF1C1C1EL),
            controlFill = primaryText.copy(alpha = 0.10f),
            accent = Color(accentHex),
            onAccent = MornyeColorMath.onAccentColor(accentHex),
            cameraAccent = Color(cameraAccentHex),
            onCameraAccent = MornyeColorMath.onAccentColor(cameraAccentHex),
        )
    } else {
        MornyeColorTokens(
            isDark = false,
            page = Color(0xFFFFFFFFL),
            groupedSurface = Color(0xFFF2F2F7L),
            elevated = Color(0xFFF2F2F7L),
            highest = Color(0xFFE5E5EAL),
            separator = Color(0xFFC6C6C8L),
            primaryText = primaryText,
            secondaryText = Color(0xFF6C6C70L),
            settingsPageBackground = Color(0xFFF2F2F7L),
            settingsGroup = Color(0xFFFFFFFFL),
            controlFill = primaryText.copy(alpha = 0.07f),
            accent = Color(accentHex),
            onAccent = MornyeColorMath.onAccentColor(accentHex),
            cameraAccent = Color(cameraAccentHex),
            onCameraAccent = MornyeColorMath.onAccentColor(cameraAccentHex),
        )
    }
}
