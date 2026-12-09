# Progress Log — Kamera

## Phase 0: Project Scaffold & CI — Done
- Created single-module Kotlin DSL Android project (`app`), package `com.time.kamera`, `minSdk 31`, `compileSdk 37`, `targetSdk 37`.
- Configured Gradle Version Catalog (`gradle/libs.versions.toml`), ktlint, Android Lint (`warningsAsErrors = true`), and GitHub Actions (`android.yml`, `release.yml`).

## Phase 1: Mornye Beta Design System — Done
- Added `core/design` tokens (`MornyeColors`, `MornyeRadii`, `MornyeSpacing`, `MornyeTypography`), including all dark/light surfaces, 7 theme accents + camera yellow `#FFD60A`, WCAG relative luminance `onAccent`, and disabled default ripple in favor of press-scale.
- Added `MornyeMotion` spring conversion (`dampingRatio = 1 - bounce`, `stiffness = (2*PI / durationSeconds)^2`) with all 8 presets (`fast`, `standard`, `slow`, `snappy`, `carry`, `landing`, `press`, `glassMorph`) and reduced-motion fallbacks.
- Added `MornyeGlass` & `Modifier.mornyeGlass` with exact fill/clarity color math (`MornyeGlassMath`), Haze 2.2.0 backdrop blur (`haze` + `haze-blur`), inner/highlight rim + outer shadow, and Android 13+ AGSL `RuntimeShader` liquid edge refraction (`MornyeLiquidShader`, strictly `@RequiresApi(33)` guarded, falls back to plain blur on Android 12 or reduced-motion).
- Added core components with dark and light `@Preview`s: `MornyeTheme`, `MornyeGlass`, `GlassCapsuleTabBar` (`carry` spring pill), `MornyeSegmentedControl`, `MornyeSwitch`, `MornyeSlider`, `MornyeSheet` (`32dp` radius, `slow` spring), `SettingsGroup`/`SettingsRow`, `AccentSwatchRow`, `IconButtonGlass`.
- Added DataStore-persisted Appearance settings (`feature/settings/AppearanceSettingsScreen`) and interactive `DesignGalleryScreen` accessible via floating `GlassCapsuleTabBar`.
- Added unit tests: `MornyeGlassMathTest`, `MornyeMotionTest`, `MornyeColorTokensTest`.

## Deferred to Next Phases
- Phase 2: Camera permissions, `CameraCapabilities`, `CameraController`, and capability debug dump screen.
- Phase 3+: Photo/Video/Slo-mo/Time-lapse/Additional modes, Gallery viewer, Camera settings, Hardening.

## Known Risks / Notes
- **Inter font assets**: `MornyeFonts.resolveFontFamily` checks `app/src/main/assets/fonts/Inter-*.ttf` at runtime and falls back cleanly to `FontFamily.SansSerif` until the Inter TTF files are placed there (external font binaries are not bundled in offline generation).
- **Haze backdrop blur limitation**: Backdrop blur captures sibling/ancestor `hazeSource` composables. For live camera preview in later phases, `PreviewView` must use `COMPATIBLE` (TextureView) mode for backdrop blur; viewfinder HUD controls will primarily use dark translucent tint without blur (`enableBackdropBlur = false`), while sheets and settings use real blur.
- **AGSL Liquid Refraction**: Active on Android 13+ (API 33+) when `glassLevel == LIQUID` and reduced-motion is off; gracefully skipped on Android 12.
