package com.time.kamera.core.design.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.time.kamera.R
import com.time.kamera.core.design.components.GlassCapsuleTabBar
import com.time.kamera.core.design.components.IconButtonGlass
import com.time.kamera.core.design.components.MornyeSegmentedControl
import com.time.kamera.core.design.components.MornyeSheet
import com.time.kamera.core.design.components.MornyeSlider
import com.time.kamera.core.design.components.MornyeSwitch
import com.time.kamera.core.design.components.SettingsGroup
import com.time.kamera.core.design.components.SettingsRow
import com.time.kamera.core.design.components.SettingsSeparator
import com.time.kamera.core.design.glass.MornyeGlass
import com.time.kamera.core.design.glass.MornyeGlassPreset
import com.time.kamera.core.design.theme.MornyeTheme
import com.time.kamera.core.design.tokens.MornyeRadii
import com.time.kamera.core.design.tokens.MornyeSpacing
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun DesignGalleryScreen(
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 32.dp),
) {
    val colors = MornyeTheme.colors
    val typography = MornyeTheme.typography

    var selectedCameraMode by remember { mutableIntStateOf(0) }
    var flashSegment by remember { mutableIntStateOf(0) }
    var mirrorFront by remember { mutableStateOf(true) }
    var exposureDemo by remember { mutableFloatStateOf(0.5f) }
    var flashActive by remember { mutableStateOf(true) }
    var timerActive by remember { mutableStateOf(false) }
    var gridActive by remember { mutableStateOf(true) }
    var sheetVisible by remember { mutableStateOf(false) }
    val sheetBackdropHaze = rememberHazeState()

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxSize()
                    .hazeSource(sheetBackdropHaze)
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
                    Column(verticalArrangement = Arrangement.spacedBy(MornyeSpacing.xs)) {
                        Text(
                            text = stringResource(R.string.gallery_title),
                            style = typography.largeTitle,
                            color = colors.primaryText,
                        )
                        Text(
                            text = stringResource(R.string.gallery_subtitle),
                            style = typography.subhead,
                            color = colors.secondaryText,
                        )
                    }
                }
            }

            item {
                SettingsGroup(title = stringResource(R.string.gallery_section_glass)) {
                    GlassPresetsShowcase(
                        modifier = Modifier.padding(MornyeSpacing.md),
                    )
                }
            }

            item {
                SettingsGroup(title = stringResource(R.string.gallery_section_mode_picker)) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(MornyeSpacing.md),
                        contentAlignment = Alignment.Center,
                    ) {
                        GlassCapsuleTabBar(
                            items =
                                listOf(
                                    stringResource(R.string.gallery_mode_photo),
                                    stringResource(R.string.gallery_mode_video),
                                    stringResource(R.string.gallery_mode_portrait),
                                    stringResource(R.string.gallery_mode_pano),
                                ),
                            selectedIndex = selectedCameraMode,
                            onSelect = { selectedCameraMode = it },
                            useCameraAccent = true,
                            enableBackdropBlur = false,
                        )
                    }
                }
            }

            item {
                SettingsGroup(title = stringResource(R.string.gallery_section_controls)) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(MornyeSpacing.md),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButtonGlass(
                            icon = Icons.Rounded.FlashOn,
                            contentDescription = stringResource(R.string.cd_flash),
                            active = flashActive,
                            useCameraAccent = true,
                            enableBackdropBlur = false,
                            onClick = { flashActive = !flashActive },
                        )
                        IconButtonGlass(
                            icon = Icons.Rounded.Timer,
                            contentDescription = stringResource(R.string.cd_timer),
                            active = timerActive,
                            useCameraAccent = true,
                            enableBackdropBlur = false,
                            onClick = { timerActive = !timerActive },
                        )
                        IconButtonGlass(
                            icon = Icons.Rounded.GridOn,
                            contentDescription = stringResource(R.string.cd_grid),
                            active = gridActive,
                            enableBackdropBlur = false,
                            onClick = { gridActive = !gridActive },
                        )
                        IconButtonGlass(
                            icon = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            enableBackdropBlur = false,
                            onClick = { sheetVisible = true },
                        )
                    }

                    SettingsSeparator()

                    Box(modifier = Modifier.padding(MornyeSpacing.md)) {
                        MornyeSegmentedControl(
                            options =
                                listOf(
                                    stringResource(R.string.gallery_segment_auto),
                                    stringResource(R.string.gallery_segment_on),
                                    stringResource(R.string.gallery_segment_off),
                                ),
                            selectedIndex = flashSegment,
                            onSelect = { flashSegment = it },
                        )
                    }

                    SettingsSeparator()

                    SettingsRow(
                        title = stringResource(R.string.gallery_switch_label),
                        subtitle = stringResource(R.string.gallery_switch_subtitle),
                        trailing = {
                            MornyeSwitch(
                                checked = mirrorFront,
                                onCheckedChange = { mirrorFront = it },
                                contentDescription = stringResource(R.string.gallery_switch_label),
                            )
                        },
                    )

                    SettingsSeparator()

                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = MornyeSpacing.rowHorizontal,
                                    vertical = MornyeSpacing.sm,
                                ),
                    ) {
                        Text(
                            text = stringResource(R.string.gallery_slider_label),
                            style = typography.body,
                            color = colors.primaryText,
                        )
                        MornyeSlider(
                            value = exposureDemo,
                            onValueChange = { exposureDemo = it },
                            contentDescription = stringResource(R.string.gallery_slider_label),
                        )
                    }

                    SettingsSeparator()

                    SettingsRow(
                        title = stringResource(R.string.gallery_open_sheet),
                        subtitle = stringResource(R.string.gallery_open_sheet_subtitle),
                        leadingIcon = Icons.Rounded.Layers,
                        showChevron = true,
                        onClick = { sheetVisible = true },
                    )
                }
            }

            item {
                SettingsGroup(title = stringResource(R.string.gallery_section_typography)) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(MornyeSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(MornyeSpacing.sm),
                    ) {
                        Text(
                            text = stringResource(R.string.gallery_type_large_title),
                            style = typography.largeTitle,
                            color = colors.primaryText,
                        )
                        Text(
                            text = stringResource(R.string.gallery_type_title),
                            style = typography.title,
                            color = colors.primaryText,
                        )
                        Text(
                            text = stringResource(R.string.gallery_type_body),
                            style = typography.body,
                            color = colors.primaryText,
                        )
                        Text(
                            text = stringResource(R.string.gallery_type_subhead),
                            style = typography.subhead,
                            color = colors.secondaryText,
                        )
                        Text(
                            text = stringResource(R.string.gallery_type_footnote),
                            style = typography.footnote,
                            color = colors.secondaryText,
                        )
                        Text(
                            text = stringResource(R.string.gallery_type_caption),
                            style = typography.caption,
                            color = colors.accent,
                        )
                    }
                }
            }
        }

        MornyeSheet(
            visible = sheetVisible,
            title = stringResource(R.string.gallery_sheet_title),
            onDismiss = { sheetVisible = false },
            hazeState = sheetBackdropHaze,
        ) {
            Text(
                text = stringResource(R.string.gallery_sheet_body),
                style = typography.body,
                color = colors.secondaryText,
            )
            SettingsGroup {
                SettingsRow(
                    title = stringResource(R.string.gallery_sheet_done),
                    onClick = { sheetVisible = false },
                )
            }
        }
    }
}

@Composable
private fun GlassPresetsShowcase(modifier: Modifier = Modifier) {
    val cardHaze = rememberHazeState()
    val colors = MornyeTheme.colors
    val typography = MornyeTheme.typography

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(MornyeRadii.card)),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .hazeSource(cardHaze)
                    .background(
                        Brush.sweepGradient(
                            colors =
                                listOf(
                                    Color(0xFF0A84FFL),
                                    Color(0xFFBF5AF2L),
                                    Color(0xFFFF375FL),
                                    Color(0xFFFF9F0AL),
                                    Color(0xFF30D158L),
                                    Color(0xFF0A84FFL),
                                ),
                        ),
                    ),
        )

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(MornyeSpacing.md),
            verticalArrangement = Arrangement.spacedBy(MornyeSpacing.sm, Alignment.CenterVertically),
        ) {
            MornyeGlass(
                radius = MornyeRadii.control,
                tintOpacity = MornyeGlassPreset.NAVIGATION.opacity(colors.isDark),
                hazeState = cardHaze,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.gallery_glass_nav_label),
                    style = typography.subhead,
                    color = colors.primaryText,
                    modifier = Modifier.padding(horizontal = MornyeSpacing.md, vertical = MornyeSpacing.sm),
                )
            }
            MornyeGlass(
                radius = MornyeRadii.control,
                tintOpacity = MornyeGlassPreset.CHROME.opacity(colors.isDark),
                hazeState = cardHaze,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.gallery_glass_chrome_label),
                    style = typography.subhead,
                    color = colors.primaryText,
                    modifier = Modifier.padding(horizontal = MornyeSpacing.md, vertical = MornyeSpacing.sm),
                )
            }
            MornyeGlass(
                radius = MornyeRadii.control,
                strong = true,
                hazeState = cardHaze,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.gallery_glass_strong_label),
                    style = typography.subhead,
                    color = colors.primaryText,
                    modifier = Modifier.padding(horizontal = MornyeSpacing.md, vertical = MornyeSpacing.sm),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DesignGalleryDarkPreview() {
    MornyeTheme(darkTheme = true) {
        DesignGalleryScreen()
    }
}

@Preview(showBackground = true)
@Composable
private fun DesignGalleryLightPreview() {
    MornyeTheme(darkTheme = false) {
        DesignGalleryScreen()
    }
}
