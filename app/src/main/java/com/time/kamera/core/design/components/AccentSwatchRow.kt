package com.time.kamera.core.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.time.kamera.R
import com.time.kamera.core.design.theme.MornyeTheme
import com.time.kamera.core.design.theme.mornyePressScale
import com.time.kamera.core.design.tokens.MornyeAccent
import com.time.kamera.core.design.tokens.MornyeColorMath
import com.time.kamera.core.design.tokens.MornyeSpacing

@Composable
fun AccentSwatchRow(
    selectedAccent: MornyeAccent,
    onSelect: (MornyeAccent) -> Unit,
    modifier: Modifier = Modifier,
    accents: List<MornyeAccent> = MornyeAccent.ThemeAccents,
) {
    val isDark = MornyeTheme.colors.isDark
    val borderColor = MornyeTheme.colors.primaryText.copy(alpha = 0.24f)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        accents.forEach { accent ->
            val isSelected = accent == selectedAccent
            val accentHex = if (isDark) accent.darkHex else accent.lightHex
            val swatchColor = Color(accentHex)
            val checkColor = MornyeColorMath.onAccentColor(accentHex)
            val label = stringResource(accent.labelRes)
            val cd =
                if (isSelected) {
                    stringResource(R.string.accent_selected_cd, label)
                } else {
                    label
                }
            val interactionSource = remember(accent) { MutableInteractionSource() }
            val touchTarget = MornyeSpacing.minTouchTarget
            val semanticsModifier =
                Modifier.semantics {
                    contentDescription = cd
                    selected = isSelected
                }

            Box(
                modifier =
                    Modifier
                        .defaultMinSize(minWidth = touchTarget, minHeight = touchTarget)
                        .mornyePressScale(interactionSource)
                        .then(semanticsModifier)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.RadioButton,
                        ) { onSelect(accent) },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .then(
                                if (isSelected) {
                                    Modifier.border(width = 2.dp, color = borderColor, shape = CircleShape)
                                } else {
                                    Modifier
                                },
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = checkColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF1C1C1E)
@Composable
private fun AccentSwatchRowDarkPreview() {
    MornyeTheme(darkTheme = true) {
        Box(modifier = Modifier.background(Color(0xFF1C1C1EL)).padding(16.dp)) {
            AccentSwatchRow(
                selectedAccent = MornyeAccent.BLUE,
                onSelect = {},
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
private fun AccentSwatchRowLightPreview() {
    MornyeTheme(darkTheme = false) {
        Box(modifier = Modifier.background(Color.White).padding(16.dp)) {
            AccentSwatchRow(
                selectedAccent = MornyeAccent.ORANGE,
                onSelect = {},
            )
        }
    }
}
