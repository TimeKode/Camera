package com.time.kamera.core.design.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer

private const val LIQUID_EDGE_AGSL = """
    uniform shader contents;
    uniform float2 resolution;
    uniform float cornerRadius;
    uniform float refractionStrength;

    float sdRoundedRect(float2 p, float2 halfSize, float radius) {
        float2 q = abs(p) - halfSize + radius;
        return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
    }

    half4 main(float2 fragCoord) {
        float2 halfSize = max(resolution * 0.5, float2(1.0));
        float r = min(cornerRadius, min(halfSize.x, halfSize.y));
        float2 centered = fragCoord - halfSize;
        float dist = sdRoundedRect(centered, halfSize, r);
        float band = max(min(halfSize.x, halfSize.y) * 0.22, 6.0);
        float edgeFactor = clamp(1.0 + dist / band, 0.0, 1.0);
        float2 dir = length(centered) > 0.001 ? normalize(centered) : float2(0.0);
        float displacement = edgeFactor * edgeFactor * band * refractionStrength;
        float2 sampleCoord = clamp(fragCoord - dir * displacement, float2(0.0), resolution - float2(1.0));
        return contents.eval(sampleCoord);
    }
"""

fun Modifier.mornyeLiquidRefraction(
    enabled: Boolean,
    cornerRadiusPx: Float,
    refractionStrength: Float = 0.30f,
): Modifier =
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        this
    } else {
        applyLiquidRefractionApi33(
            cornerRadiusPx = cornerRadiusPx,
            refractionStrength = refractionStrength,
        )
    }

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun Modifier.applyLiquidRefractionApi33(
    cornerRadiusPx: Float,
    refractionStrength: Float,
): Modifier =
    composed {
        val shader = remember { RuntimeShader(LIQUID_EDGE_AGSL) }
        this.graphicsLayer {
            if (size.width > 1f && size.height > 1f) {
                shader.setFloatUniform("resolution", size.width, size.height)
                shader.setFloatUniform("cornerRadius", cornerRadiusPx)
                shader.setFloatUniform("refractionStrength", refractionStrength)
                renderEffect =
                    RenderEffect
                        .createRuntimeShaderEffect(shader, "contents")
                        .asComposeRenderEffect()
            }
        }
    }
