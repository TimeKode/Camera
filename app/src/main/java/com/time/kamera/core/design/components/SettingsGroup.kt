package com.time.kamera.core.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.time.kamera.R
import com.time.kamera.core.design.theme.MornyeTheme
import com.time.kamera.core.design.theme.mornyePressScale
import com.time.kamera.core.design.tokens.MornyeRadii
import com.time.kamera.core.design.tokens.MornyeSpacing

@Composable
fun SettingsGroup(
    modifier: Modifier = Modifier,
    title: String? = null,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MornyeTheme.colors
    val typography = MornyeTheme.typography

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(MornyeSpacing.sm),
    ) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title.uppercase(),
                style = typography.caption,
                color = colors.secondaryText,
                modifier = Modifier.padding(horizontal = MornyeSpacing.lg),
            )
        }
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(MornyeRadii.settingsGroup))
                    .background(colors.settingsGroup),
            content = content,
        )
        if (!footer.isNullOrBlank()) {
            Text(
                text = footer,
                style = typography.footnote,
                color = colors.secondaryText,
                modifier = Modifier.padding(horizontal = MornyeSpacing.lg),
            )
        }
    }
}

@Composable
fun SettingsSeparator(modifier: Modifier = Modifier) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(start = MornyeSpacing.rowHorizontal)
                .height(0.5.dp)
                .background(MornyeTheme.colors.separator),
    )
}

@Composable
fun SettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = MornyeTheme.colors
    val typography = MornyeTheme.typography
    val interactionSource = remember { MutableInteractionSource() }

    val clickModifier =
        if (onClick != null) {
            Modifier
                .mornyePressScale(interactionSource)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                )
        } else {
            Modifier
        }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = MornyeSpacing.minTouchTarget)
                .then(clickModifier)
                .padding(
                    horizontal = MornyeSpacing.rowHorizontal,
                    vertical = MornyeSpacing.rowVertical,
                ),
        horizontalArrangement = Arrangement.spacedBy(MornyeSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = typography.body,
                color = colors.primaryText,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = typography.footnote,
                    color = colors.secondaryText,
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = stringResource(R.string.cd_chevron),
                tint = colors.secondaryText,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun SettingsGroupDarkPreview() {
    MornyeTheme(darkTheme = true) {
        Box(modifier = Modifier.background(Color.Black).padding(16.dp)) {
            SettingsGroup(
                title = stringResource(R.string.appearance_section_glass),
                footer = stringResource(R.string.appearance_camera_accent_note),
            ) {
                SettingsRow(
                    title = stringResource(R.string.appearance_glass_outlines),
                    subtitle = stringResource(R.string.appearance_glass_outlines_subtitle),
                    leadingIcon = Icons.Rounded.Tune,
                    showChevron = true,
                    onClick = {},
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF2F2F7)
@Composable
private fun SettingsGroupLightPreview() {
    MornyeTheme(darkTheme = false) {
        Box(modifier = Modifier.background(Color(0xFFF2F2F7L)).padding(16.dp)) {
            SettingsGroup(
                title = stringResource(R.string.appearance_section_glass),
            ) {
                SettingsRow(
                    title = stringResource(R.string.appearance_glass_outlines),
                    subtitle = stringResource(R.string.appearance_glass_outlines_subtitle),
                    leadingIcon = Icons.Rounded.Tune,
                    showChevron = true,
                    onClick = {},
                )
            }
        }
    }
}
