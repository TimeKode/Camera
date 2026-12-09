package com.time.kamera.feature.settings

import com.time.kamera.core.design.glass.MornyeGlassConfig
import com.time.kamera.core.design.glass.MornyeGlassLevel
import com.time.kamera.core.design.tokens.MornyeAccent

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

data class AppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accent: MornyeAccent = MornyeAccent.BLUE,
    val glassClarity: Float = MornyeGlassConfig.DEFAULT_CLARITY,
    val glassLevel: MornyeGlassLevel = MornyeGlassLevel.LIQUID,
    val glassOutlines: Boolean = true,
    val useSystemFont: Boolean = false,
) {
    fun toGlassConfig(): MornyeGlassConfig =
        MornyeGlassConfig(
            clarity = glassClarity.coerceIn(0f, 1f),
            outlines = glassOutlines,
            level = glassLevel,
        )
}
