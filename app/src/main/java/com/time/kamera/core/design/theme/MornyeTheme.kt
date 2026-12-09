package com.time.kamera.core.design.theme

import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.platform.LocalContext
import com.time.kamera.core.design.glass.MornyeGlassConfig
import com.time.kamera.core.design.motion.MornyeMotion
import com.time.kamera.core.design.tokens.MornyeAccent
import com.time.kamera.core.design.tokens.MornyeColorTokens
import com.time.kamera.core.design.tokens.MornyeFonts
import com.time.kamera.core.design.tokens.MornyeTypography
import com.time.kamera.core.design.tokens.mornyeColors
import com.time.kamera.core.design.tokens.mornyeTypography
import dev.chrisbanes.haze.HazeState

val LocalMornyeColors = staticCompositionLocalOf { mornyeColors(isDark = true) }
val LocalMornyeTypography = staticCompositionLocalOf { mornyeTypography() }
val LocalMornyeGlassConfig = staticCompositionLocalOf { MornyeGlassConfig() }
val LocalMornyeReducedMotion = staticCompositionLocalOf { false }
val LocalMornyeHazeState = staticCompositionLocalOf<HazeState?> { null }

private object NoOpIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = NoOpNode()

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = System.identityHashCode(this)

    private class NoOpNode :
        Modifier.Node(),
        DrawModifierNode {
        override fun ContentDrawScope.draw() {
            drawContent()
        }
    }
}

object MornyeTheme {
    val colors: MornyeColorTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalMornyeColors.current

    val typography: MornyeTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalMornyeTypography.current

    val glass: MornyeGlassConfig
        @Composable
        @ReadOnlyComposable
        get() = LocalMornyeGlassConfig.current

    val reducedMotion: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalMornyeReducedMotion.current
}

@Composable
fun MornyeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accent: MornyeAccent = MornyeAccent.BLUE,
    glassConfig: MornyeGlassConfig = MornyeGlassConfig(),
    useSystemFont: Boolean = false,
    reducedMotionOverride: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colors = remember(darkTheme, accent) { mornyeColors(isDark = darkTheme, accent = accent) }
    val fontFamily = remember(context, useSystemFont) { MornyeFonts.resolveFontFamily(context, useSystemFont) }
    val typography = remember(fontFamily) { mornyeTypography(fontFamily) }
    val reducedMotion =
        reducedMotionOverride ?: remember(context) {
            val scale =
                runCatching {
                    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
                }.getOrDefault(1f)
            scale == 0f
        }

    val materialColorScheme =
        if (darkTheme) {
            darkColorScheme(
                primary = colors.accent,
                onPrimary = colors.onAccent,
                background = colors.page,
                onBackground = colors.primaryText,
                surface = colors.groupedSurface,
                onSurface = colors.primaryText,
                surfaceVariant = colors.elevated,
                onSurfaceVariant = colors.secondaryText,
                outline = colors.separator,
            )
        } else {
            lightColorScheme(
                primary = colors.accent,
                onPrimary = colors.onAccent,
                background = colors.page,
                onBackground = colors.primaryText,
                surface = colors.groupedSurface,
                onSurface = colors.primaryText,
                surfaceVariant = colors.elevated,
                onSurfaceVariant = colors.secondaryText,
                outline = colors.separator,
            )
        }

    CompositionLocalProvider(
        LocalMornyeColors provides colors,
        LocalMornyeTypography provides typography,
        LocalMornyeGlassConfig provides glassConfig,
        LocalMornyeReducedMotion provides reducedMotion,
        LocalIndication provides NoOpIndication,
    ) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            content = content,
        )
    }
}

fun Modifier.mornyePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f,
): Modifier =
    composed {
        val isPressed by interactionSource.collectIsPressedAsState()
        val reducedMotion = MornyeTheme.reducedMotion
        val targetScale = if (isPressed && !reducedMotion) pressedScale else 1f
        val scale by animateFloatAsState(
            targetValue = targetScale,
            animationSpec = MornyeMotion.press.spec(reducedMotion),
            label = "mornyePressScale",
        )
        this.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    }
