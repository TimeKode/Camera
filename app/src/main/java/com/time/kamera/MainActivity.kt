package com.time.kamera

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.time.kamera.core.design.components.GlassCapsuleTabBar
import com.time.kamera.core.design.gallery.DesignGalleryScreen
import com.time.kamera.core.design.theme.LocalMornyeHazeState
import com.time.kamera.core.design.theme.MornyeTheme
import com.time.kamera.core.design.tokens.MornyeSpacing
import com.time.kamera.feature.settings.AppearanceSettingsScreen
import com.time.kamera.feature.settings.AppearanceViewModel
import com.time.kamera.feature.settings.ThemeMode
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent {
            KameraDesignSystemRoot(
                onUpdateSystemBars = { isDark ->
                    val style =
                        if (isDark) {
                            SystemBarStyle.dark(Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                        }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                },
            )
        }
    }
}

@Composable
private fun KameraDesignSystemRoot(
    onUpdateSystemBars: (Boolean) -> Unit,
    appearanceViewModel: AppearanceViewModel = viewModel(),
) {
    val settings by appearanceViewModel.settings.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val isDark =
        when (settings.themeMode) {
            ThemeMode.SYSTEM -> systemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }

    LaunchedEffect(isDark) {
        onUpdateSystemBars(isDark)
    }

    MornyeTheme(
        darkTheme = isDark,
        accent = settings.accent,
        glassConfig = settings.toGlassConfig(),
        useSystemFont = settings.useSystemFont,
    ) {
        val rootHazeState = rememberHazeState()
        var selectedTab by rememberSaveable { mutableIntStateOf(0) }

        CompositionLocalProvider(LocalMornyeHazeState provides rootHazeState) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .hazeSource(rootHazeState),
                ) {
                    if (selectedTab == 0) {
                        DesignGalleryScreen()
                    } else {
                        AppearanceSettingsScreen(
                            settings = settings,
                            onThemeModeChange = appearanceViewModel::setThemeMode,
                            onAccentChange = appearanceViewModel::setAccent,
                            onGlassClarityChange = appearanceViewModel::setGlassClarity,
                            onGlassLevelChange = appearanceViewModel::setGlassLevel,
                            onGlassOutlinesChange = appearanceViewModel::setGlassOutlines,
                            onUseSystemFontChange = appearanceViewModel::setUseSystemFont,
                        )
                    }
                }

                GlassCapsuleTabBar(
                    items =
                        listOf(
                            stringResource(R.string.nav_gallery),
                            stringResource(R.string.nav_appearance),
                        ),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it },
                    hazeState = rootHazeState,
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = MornyeSpacing.lg),
                )
            }
        }
    }
}
