package com.time.kamera.core.design.glass

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.time.kamera.core.design.theme.LocalMornyeHazeState
import com.time.kamera.core.design.theme.MornyeTheme
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur

fun Modifier.mornyeGlass(
    radius: Dp,
    strong: Boolean = false,
    tintOpacity: Float? = null,
    hazeState: HazeState? = null,
    enableBackdropBlur: Boolean = true,
): Modifier =
    composed {
        val colors = MornyeTheme.colors
        val glassConfig = MornyeTheme.glass
        val reducedMotion = MornyeTheme.reducedMotion
        val effectiveHazeState = hazeState ?: LocalMornyeHazeState.current
        val density = LocalDensity.current
        val shape: Shape = RoundedCornerShape(radius)

        val fillColor =
            MornyeGlassMath.computeFillColor(
                isDark = colors.isDark,
                clarity = glassConfig.clarity,
                level = glassConfig.level,
                strong = strong,
                tintOpacity = tintOpacity,
            )
        val blurRadius =
            if (enableBackdropBlur) {
                MornyeGlassMath.computeBlurRadius(
                    level = glassConfig.level,
                    clarity = glassConfig.clarity,
                )
            } else {
                0.dp
            }
        val shouldApplyBlur =
            enableBackdropBlur &&
                effectiveHazeState != null &&
                blurRadius > 0.dp &&
                glassConfig.level != MornyeGlassLevel.FLAT

        val shouldApplyLiquidShader =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                glassConfig.level == MornyeGlassLevel.LIQUID &&
                glassConfig.liquidShaderEnabled &&
                !reducedMotion &&
                blurRadius > 0.dp

        val blurStyle =
            remember(blurRadius) {
                HazeBlurStyle {
                    blurEnabled(true)
                    blurRadius(blurRadius)
                }
            }

        val shadowModifier =
            if (glassConfig.outlines) {
                val shadowColor = Color.Black.copy(alpha = if (colors.isDark) 0.14f else 0.08f)
                Modifier.shadow(
                    elevation = 8.dp,
                    shape = shape,
                    ambientColor = shadowColor,
                    spotColor = shadowColor,
                )
            } else {
                Modifier
            }

        val blurModifier =
            if (shouldApplyBlur && effectiveHazeState != null) {
                Modifier.hazeBlur(
                    input = HazeInput.Sources(effectiveHazeState),
                    style = blurStyle,
                )
            } else {
                Modifier
            }

        val radiusPx = with(density) { radius.toPx() }
        val rimModifier =
            if (glassConfig.outlines) {
                Modifier.mornyeGlassRim(
                    radius = radius,
                    isDark = colors.isDark,
                )
            } else {
                Modifier
            }

        val liquidModifier =
            Modifier.mornyeLiquidRefraction(
                enabled = shouldApplyLiquidShader,
                cornerRadiusPx = radiusPx,
            )

        this
            .then(shadowModifier)
            .clip(shape)
            .then(blurModifier)
            .then(liquidModifier)
            .background(color = fillColor, shape = shape)
            .then(rimModifier)
    }

private fun Modifier.mornyeGlassRim(
    radius: Dp,
    isDark: Boolean,
): Modifier =
    this.drawWithContent {
        drawContent()
        val cornerPx = radius.toPx()
        val innerStrokeWidth = 0.5.dp.toPx()
        val highlightWidth = 0.6.dp.toPx()
        val innerStrokeColor = Color.Black.copy(alpha = if (isDark) 0.50f else 0.16f)

        drawRoundRect(
            color = innerStrokeColor,
            topLeft = Offset(innerStrokeWidth / 2f, innerStrokeWidth / 2f),
            size = Size(size.width - innerStrokeWidth, size.height - innerStrokeWidth),
            cornerRadius = CornerRadius(cornerPx, cornerPx),
            style = Stroke(width = innerStrokeWidth),
        )

        val highlightBrush =
            Brush.verticalGradient(
                0.00f to Color.White.copy(alpha = 0.25f),
                0.14f to Color.White.copy(alpha = 0.05f),
                0.50f to Color.Black.copy(alpha = 0.04f),
                0.86f to Color.White.copy(alpha = 0.05f),
                1.00f to Color.White.copy(alpha = 0.15f),
            )
        val inset = innerStrokeWidth + highlightWidth / 2f
        val rectWidth = (size.width - inset * 2f).coerceAtLeast(0f)
        val rectHeight = (size.height - inset * 2f).coerceAtLeast(0f)
        drawRoundRect(
            brush = highlightBrush,
            topLeft = Offset(inset, inset),
            size = Size(rectWidth, rectHeight),
            cornerRadius = CornerRadius((cornerPx - innerStrokeWidth).coerceAtLeast(0f)),
            style = Stroke(width = highlightWidth),
        )
    }

@Composable
fun MornyeGlass(
    radius: Dp,
    modifier: Modifier = Modifier,
    strong: Boolean = false,
    tintOpacity: Float? = null,
    hazeState: HazeState? = null,
    enableBackdropBlur: Boolean = true,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier =
            modifier.mornyeGlass(
                radius = radius,
                strong = strong,
                tintOpacity = tintOpacity,
                hazeState = hazeState,
                enableBackdropBlur = enableBackdropBlur,
            ),
        contentAlignment = contentAlignment,
        content = content,
    )
}
