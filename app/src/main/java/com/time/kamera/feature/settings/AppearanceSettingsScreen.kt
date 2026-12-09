package com.time.kamera.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.time.kamera.BuildConfig
import com.time.kamera.R
import com.time.kamera.core.design.components.AccentSwatchRow
import com.time.kamera.core.design.components.IconButtonGlass
import com.time.kamera.core.design.components.MornyeSegmentedControl
import com.time.kamera.core.design.components.MornyeSlider
import com.time.kamera.core.design.components.MornyeSwitch
import com.time.kamera.core.design.components.SettingsGroup
import com.time.kamera.core.design.components.SettingsRow
import com.time.kamera.core.design.components.SettingsSeparator
import com.time.kamera.core.design.glass.MornyeGlass
import com.time.kamera.core.design.glass.MornyeGlassLevel
import com.time.kamera.core.design.theme.MornyeTheme
import com.time.kamera.core.design.tokens.MornyeAccent
import com.time.kamera.core.design.tokens.MornyeRadii
import com.time.kamera.core.design.tokens.MornyeSpacing
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.math.roundToInt

@Composable
fun AppearanceSettingsScreen(
    settings: AppearanceSettings,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentChange: (MornyeAccent) -> Unit,
    onGlassClarityChange: (Float) -> Unit,
    onGlassLevelChange: (MornyeGlassLevel) -> Unit,
    onGlassOutlinesChange: (Boolean) -> Unit,
    onUseSystemFontChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onOpenGallery: (() -> Unit)? = null,
    onOpenCapabilityDebug: (() -> Unit)? = null,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 32.dp),
) {
    val colors = MornyeTheme.colors
    val typography = MornyeTheme.typography

    LazyColumn(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.settingsPageBackground),
        contentPadding =
            PaddingValues(
                start = MornyeSpacing.lg,
                end = MornyeSpacing.lg,
                top = MornyeSpacing.xl,
                bottom = bottomContentPadding.calculateBottomPadding() + MornyeSpacing.xl,
            ),
        verticalArrangement = Arrangement.spacedBy(MornyeSpacing.xl),
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(MornyeSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onBack != null) {
                    IconButtonGlass(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        enableBackdropBlur = false,
                        onClick = onBack,
                    )
                }
                Text(
                    text = stringResource(R.string.appearance_title),
                    style = typography.largeTitle,
                    color = colors.primaryText,
                )
            }
        }

        item {
            SettingsGroup(title = stringResource(R.string.appearance_section_mode)) {
                Box(modifier = Modifier.padding(MornyeSpacing.md)) {
                    MornyeSegmentedControl(
                        options =
                            listOf(
                                stringResource(R.string.appearance_mode_system),
                                stringResource(R.string.appearance_mode_light),
                                stringResource(R.string.appearance_mode_dark),
                            ),
                        selectedIndex = settings.themeMode.ordinal,
                        onSelect = { index -> onThemeModeChange(ThemeMode.entries[index]) },
                    )
                }
            }
        }

        item {
            SettingsGroup(
                title = stringResource(R.string.appearance_section_accent),
                footer = stringResource(R.string.appearance_camera_accent_note),
            ) {
                Box(
                    modifier =
                        Modifier.padding(
                            horizontal = MornyeSpacing.md,
                            vertical = MornyeSpacing.sm,
                        ),
                ) {
                    AccentSwatchRow(
                        selectedAccent = settings.accent,
                        onSelect = onAccentChange,
                    )
                }
            }
        }

        item {
            SettingsGroup(title = stringResource(R.string.appearance_section_glass)) {
                LiveGlassPreviewBanner(
                    modifier =
                        Modifier.padding(
                            start = MornyeSpacing.md,
                            end = MornyeSpacing.md,
                            top = MornyeSpacing.md,
                            bottom = MornyeSpacing.sm,
                        ),
                )

                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = MornyeSpacing.rowHorizontal,
                                vertical = MornyeSpacing.sm,
                            ),
                    verticalArrangement = Arrangement.spacedBy(MornyeSpacing.xs),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.appearance_glass_clarity),
                            style = typography.body,
                            color = colors.primaryText,
                        )
                        Text(
                            text =
                                stringResource(
                                    R.string.appearance_glass_clarity_percent,
                                    (settings.glassClarity * 100f).roundToInt(),
                                ),
                            style = typography.subhead,
                            color = colors.secondaryText,
                        )
                    }
                    MornyeSlider(
                        value = settings.glassClarity,
                        onValueChange = onGlassClarityChange,
                        contentDescription = stringResource(R.string.appearance_glass_clarity),
                    )
                }

                SettingsSeparator()

                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = MornyeSpacing.rowHorizontal,
                                vertical = MornyeSpacing.md,
                            ),
                    verticalArrangement = Arrangement.spacedBy(MornyeSpacing.sm),
                ) {
                    Text(
                        text = stringResource(R.string.appearance_glass_level),
                        style = typography.body,
                        color = colors.primaryText,
                    )
                    MornyeSegmentedControl(
                        options =
                            listOf(
                                stringResource(R.string.appearance_glass_level_flat),
                                stringResource(R.string.appearance_glass_level_frosted),
                                stringResource(R.string.appearance_glass_level_liquid),
                            ),
                        selectedIndex = settings.glassLevel.ordinal,
                        onSelect = { index -> onGlassLevelChange(MornyeGlassLevel.entries[index]) },
                    )
                }

                SettingsSeparator()

                SettingsRow(
                    title = stringResource(R.string.appearance_glass_outlines),
                    subtitle = stringResource(R.string.appearance_glass_outlines_subtitle),
                    trailing = {
                        MornyeSwitch(
                            checked = settings.glassOutlines,
                            onCheckedChange = onGlassOutlinesChange,
                            contentDescription = stringResource(R.string.appearance_glass_outlines),
                        )
                    },
                )
            }
        }

        item {
            SettingsGroup(title = stringResource(R.string.appearance_section_typography)) {
                SettingsRow(
                    title = stringResource(R.string.appearance_use_system_font),
                    subtitle = stringResource(R.string.appearance_use_system_font_subtitle),
                    trailing = {
                        MornyeSwitch(
                            checked = settings.useSystemFont,
                            onCheckedChange = onUseSystemFontChange,
                            contentDescription = stringResource(R.string.appearance_use_system_font),
                        )
                    },
                )
            }
        }

        item {
            SettingsGroup(
                title = stringResource(R.string.settings_section_about),
                footer = stringResource(R.string.settings_version_long_press_hint),
            ) {
                if (onOpenGallery != null) {
                    SettingsRow(
                        title = stringResource(R.string.gallery_subtitle),
                        leadingIcon = Icons.Rounded.Palette,
                        showChevron = true,
                        onClick = onOpenGallery,
                    )
                    SettingsSeparator()
                }
                val longPressModifier =
                    if (onOpenCapabilityDebug != null) {
                        Modifier.pointerInput(onOpenCapabilityDebug) {
                            detectTapGestures(onLongPress = { onOpenCapabilityDebug() })
                        }
                    } else {
                        Modifier
                    }
                SettingsRow(
                    title = stringResource(R.string.settings_version_title),
                    leadingIcon = Icons.Rounded.Info,
                    modifier = longPressModifier,
                    trailing = {
                        Text(
                            text =
                                stringResource(
                                    R.string.settings_version_value,
                                    BuildConfig.VERSION_NAME,
                                    BuildConfig.VERSION_CODE,
                                ),
                            style = typography.subhead,
                            color = colors.secondaryText,
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun LiveGlassPreviewBanner(modifier: Modifier = Modifier) {
    val previewHaze = rememberHazeState()
    val colors = MornyeTheme.colors
    val typography = MornyeTheme.typography

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(MornyeRadii.card)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .hazeSource(previewHaze)
                    .background(
                        Brush.linearGradient(
                            colors =
                                listOf(
                                    Color(0xFFFF375FL),
                                    Color(0xFFFF9F0AL),
                                    Color(0xFF30D158L),
                                    Color(0xFF0A84FFL),
                                    Color(0xFFBF5AF2L),
                                ),
                        ),
                    ),
        ) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFFD60AL).copy(alpha = 0.85f)),
            )
            Box(
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(14.dp)
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF64D2FFL).copy(alpha = 0.85f)),
            )
        }

        MornyeGlass(
            radius = MornyeRadii.card,
            hazeState = previewHaze,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MornyeSpacing.lg),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(MornyeSpacing.lg),
                horizontalArrangement = Arrangement.spacedBy(MornyeSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(26.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.appearance_glass_preview_title),
                        style = typography.title,
                        color = colors.primaryText,
                    )
                    Text(
                        text = stringResource(R.string.appearance_glass_preview_subtitle),
                        style = typography.footnote,
                        color = colors.secondaryText,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AppearanceSettingsDarkPreview() {
    MornyeTheme(darkTheme = true) {
        AppearanceSettingsScreen(
            settings = AppearanceSettings(themeMode = ThemeMode.DARK),
            onThemeModeChange = {},
            onAccentChange = {},
            onGlassClarityChange = {},
            onGlassLevelChange = {},
            onGlassOutlinesChange = {},
            onUseSystemFontChange = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AppearanceSettingsLightPreview() {
    MornyeTheme(darkTheme = false) {
        AppearanceSettingsScreen(
            settings = AppearanceSettings(themeMode = ThemeMode.LIGHT),
            onThemeModeChange = {},
            onAccentChange = {},
            onGlassClarityChange = {},
            onGlassLevelChange = {},
            onGlassOutlinesChange = {},
            onUseSystemFontChange = {},
        )
    }
}
