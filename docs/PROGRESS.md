# Progress Log — Kamera

## Phase 0: Project Scaffold & CI — Done
- Created single-module Kotlin DSL Android project (`app`), package `com.time.kamera`, `minSdk 31`, `compileSdk 37`, `targetSdk 37`.
- Configured Gradle Version Catalog (`gradle/libs.versions.toml`), ktlint, Android Lint (`warningsAsErrors = true`), and GitHub Actions (`android.yml`, `release.yml`).

## Phase 1: Mornye Beta Design System — Done
- Built `core/design` tokens, `MornyeMotion` spring presets (`FiniteAnimationSpec`), `MornyeGlass` (Haze 2.2.0 + Android 13+ AGSL refraction), core components with dark/light previews, DataStore-backed `AppearanceSettingsScreen`, and `DesignGalleryScreen`.

## Phase 2: Camera Core & Capability Detection — Done
- Added `CAMERA` permission + `CameraPermissionScreen`, pure Kotlin `CameraCapabilities` + `CameraCapabilitiesMapper`, `CameraCapabilitiesInspector`, `CameraController` / `CameraXController`, `KameraWindowSizeClass`, and hidden `CapabilityDebugScreen` (Settings → long-press Version).

## Phase 3: Photo Mode (iOS Camera Core UI) — Done
- Built dark iOS-layout `PhotoModeScreen` using `MornyeGlass` (tint without blur over viewfinder), yellow `#FFD60A` active camera accent, press-scale feedback, and `carry`-spring capsule mode picker.
- Top bar + expandable extra controls drawer (`PhotoTopControls`): capability-gated Flash (`Auto/On/Off`), Night & HDR CameraX Extensions (with Night exposure-second estimate when reported by `ExtensionsManager.getEstimatedCaptureLatencyRange`), Timer (`Off/3s/10s`), Aspect Ratio (`4:3` / `16:9` / `1:1` animated with `carry` spring), 3×3 Grid, Horizon Level (`Sensor.TYPE_ROTATION_VECTOR` / gravity split-line), Mirror Front Camera, Ultra HDR (`JPEG_R`, strictly API 34+ guarded), and Shutter Sound toggle (respecting `MediaActionSound.mustPlayShutterSound()` on API 33+).
- Viewfinder interactions: smooth pinch-to-zoom, capability-derived zoom lens chips with spring tap animation + live zoom readout (`2.3x`) + long-press logarithmic `ZoomDialControl`, tap-to-focus yellow reticle + long-press `AE/AF LOCK` + vertical sun-icon exposure drag.
- Capture pipeline: single capture, countdown timer overlay + haptics, hold-to-burst on shutter or volume keys with live burst counter, volume keys as shutter, `OrientationEventListener` capture rotation & rotating HUD icons, shutter blink animation, MediaStore saving to `Pictures/Kamera` (native `OutputFileOptions` for 4:3/16:9 preserving Ultra HDR gain maps; EXIF-aware center crop for 1:1), and automatic latest-photo thumbnail refresh.
- Added `@Preview`s for all control states (`PhotoControlsPreviews.kt`) and unit tests: `ZoomRampMathTest`, `PhotoTimerStateMachineTest`, `FocusLockStateMachineTest`.

## Deferred to Next Phases
- Phase 4: Video, Slo-mo, Time-lapse modes (adding Video/Slo-mo/Time-lapse to capsule mode picker + `RECORD_AUDIO` on-demand).
- Phase 5A/5B: Square mode, Portrait (BOKEH/ML Kit), Pro/RAW, Pano, Live approximation, QR scanner, Photographic Styles.
- Phase 6: Built-in MediaStore/Media3 gallery viewer (currently tapping last-photo thumbnail opens the system gallery intent), full Camera Settings + location EXIF setting.
- Phase 7: Hardening, performance baseline profile, thermal/low-RAM handling, foldables tabletop mode, release readiness.

## Known Risks / Notes
- Vendor CameraX Extensions (`HDR`, `NIGHT`) availability and latency estimates vary widely across OEMs; unsupported extensions are automatically hidden.
- On Android 12–13 devices without `JPEG_R` support, Ultra HDR controls are hidden automatically.
- Location EXIF hook is wired into `CameraController.takePhoto(location = ...)` and `PhotoMediaStore`, remaining `null` until the opt-in Location Tags setting is added in Phase 6.
