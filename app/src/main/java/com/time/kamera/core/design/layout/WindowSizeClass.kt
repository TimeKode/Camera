package com.time.kamera.core.design.layout

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class WindowWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED,
}

enum class WindowHeightClass {
    COMPACT,
    MEDIUM,
    EXPANDED,
}

@Immutable
data class KameraWindowSizeClass(
    val widthClass: WindowWidthClass,
    val heightClass: WindowHeightClass,
) {
    val isWideLayout: Boolean
        get() = widthClass != WindowWidthClass.COMPACT || heightClass == WindowHeightClass.COMPACT

    companion object {
        fun calculate(
            widthDp: Dp,
            heightDp: Dp,
        ): KameraWindowSizeClass {
            val width =
                when {
                    widthDp < 600.dp -> WindowWidthClass.COMPACT
                    widthDp < 840.dp -> WindowWidthClass.MEDIUM
                    else -> WindowWidthClass.EXPANDED
                }
            val height =
                when {
                    heightDp < 480.dp -> WindowHeightClass.COMPACT
                    heightDp < 900.dp -> WindowHeightClass.MEDIUM
                    else -> WindowHeightClass.EXPANDED
                }
            return KameraWindowSizeClass(widthClass = width, heightClass = height)
        }
    }
}
