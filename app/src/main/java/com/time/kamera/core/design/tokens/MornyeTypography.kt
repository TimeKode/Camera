package com.time.kamera.core.design.tokens

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class MornyeTypography(
    val largeTitle: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val subhead: TextStyle,
    val footnote: TextStyle,
    val caption: TextStyle,
)

object MornyeFonts {
    private const val FONTS_DIR = "fonts"
    private const val INTER_REGULAR = "Inter-Regular.ttf"
    private const val INTER_MEDIUM = "Inter-Medium.ttf"
    private const val INTER_SEMIBOLD = "Inter-SemiBold.ttf"
    private const val INTER_BOLD = "Inter-Bold.ttf"

    fun resolveFontFamily(
        context: Context,
        useSystemFont: Boolean,
    ): FontFamily {
        if (useSystemFont) return FontFamily.SansSerif
        val rawFiles = runCatching { context.assets.list(FONTS_DIR) }.getOrNull()
        val bundled = rawFiles.orEmpty().toSet()
        val fonts = mutableListOf<Font>()
        if (INTER_REGULAR in bundled) {
            fonts += Font("$FONTS_DIR/$INTER_REGULAR", context.assets, FontWeight.Normal)
        }
        if (INTER_MEDIUM in bundled) {
            fonts += Font("$FONTS_DIR/$INTER_MEDIUM", context.assets, FontWeight.Medium)
        }
        if (INTER_SEMIBOLD in bundled) {
            fonts += Font("$FONTS_DIR/$INTER_SEMIBOLD", context.assets, FontWeight.SemiBold)
        }
        if (INTER_BOLD in bundled) {
            fonts += Font("$FONTS_DIR/$INTER_BOLD", context.assets, FontWeight.Bold)
        }
        return if (fonts.isNotEmpty()) FontFamily(fonts) else FontFamily.SansSerif
    }
}

fun mornyeTypography(fontFamily: FontFamily = FontFamily.SansSerif): MornyeTypography =
    MornyeTypography(
        largeTitle =
            TextStyle(
                fontFamily = fontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 34.sp,
                lineHeight = 41.sp,
                letterSpacing = 0.37.sp,
            ),
        title =
            TextStyle(
                fontFamily = fontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                lineHeight = 25.sp,
            ),
        body =
            TextStyle(
                fontFamily = fontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 17.sp,
                lineHeight = 22.sp,
            ),
        subhead =
            TextStyle(
                fontFamily = fontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                letterSpacing = (-0.23).sp,
            ),
        footnote =
            TextStyle(
                fontFamily = fontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                letterSpacing = (-0.08).sp,
            ),
        caption =
            TextStyle(
                fontFamily = fontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                letterSpacing = (-0.24).sp,
            ),
    )
