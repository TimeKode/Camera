# Progress Log — Kamera

## Phase 0: Project Scaffold & CI — Done
- Created single-module Kotlin DSL Android project (`app`), package `com.time.kamera`, `minSdk 31`, `compileSdk 37`, `targetSdk 37`.
- Configured Gradle Version Catalog (`gradle/libs.versions.toml`), ktlint, Android Lint (`warningsAsErrors = true`), and GitHub Actions (`android.yml`, `release.yml`).

## Phase 1: Mornye Beta Design System — Done
- Built `core/design` tokens, `MornyeMotion` spring presets (`FiniteAnimationSpec`), `MornyeGlass` (Haze 2.2.0 + Android 13+ AGSL refraction), core components with dark/light previews, DataStore-backed `AppearanceSettingsScreen`, and `DesignGalleryScreen`.
- Added unit tests for glass color math, spring conversion, and color contrast.

## Phase 2: Camera Core & Capability Detection — Done
- Added `CAMERA` permission (`RECORD_AUDIO` deferred to Phase 4, location deferred to Phase 6) and a Mornye-styled `CameraPermissionScreen` with explanation and "Open Settings" fallback.
- Built pure Kotlin `CameraCapabilities` model (`core/camera/capabilities/`) and `CameraCapabilitiesMapper` from `RawCameraCharacteristicsSnapshot`:
  - Back/front cameras, logical multi-camera & physical camera IDs, focal lengths & equivalent zoom factors, real-hardware zoom chip derivation, min/max zoom, ultra-wide detection.
  - Flash/torch, AF modes, AE/AF region counts, exposure compensation range & step.
  - Output formats: JPEG, Ultra HDR `JPEG_R` (strictly API 34+ guarded), RAW `DNG`.
  - Video: supported qualities (`SD`/`HD`/`FHD`/`UHD`), AE FPS ranges, high-speed profiles (`CONSTRAINED_HIGH_SPEED`), video stabilization modes, 10-bit HDR dynamic ranges.
  - CameraX Extensions availability (`HDR`, `NIGHT`, `BOKEH`, `FACE_RETOUCH`, `AUTO`), sensor orientation, aspect ratios (4:3, 16:9, 1:1 via crop).
- Built `CameraController` interface + `CameraXController` (binds `Preview + ImageCapture + VideoCapture` with automatic 2-use-case fallback on restricted devices; observes zoom/torch/camera error states) + `FakeCameraController` for unit tests.
- Built minimal full-screen `CameraPreviewScreen` with `KameraWindowSizeClass` adaptive layout, lifecycle start/stop binding, and `SavedStateHandle` process-death restoration in `CameraViewModel`.
- Built hidden `CapabilityDebugScreen` accessible via **long-press on Version** in Settings, with full text dump and one-tap Copy to Clipboard.
- Added unit tests: `CameraCapabilitiesMapperTest` and `CameraControllerStateTest`.

## Deferred to Next Phases
- Phase 3: Full iOS-like Photo mode UI (shutter, zoom dial, tap-to-focus reticle, AE/AF lock, exposure drag, timer, grid/level, burst, MediaStore save, Ultra HDR & Extensions capture).
- Phase 4+: Video, Slo-mo, Time-lapse, Square/Portrait/RAW/Pano/Live/QR/Styles, Gallery viewer, Camera settings, Hardening.

## Known Risks / Notes
- Some OEMs do not expose all physical camera IDs or vendor CameraX Extensions on third-party apps; use the hidden **Camera Capabilities** debug dump (Settings → long-press Version → Copy) to inspect exact hardware flags on your phone before debugging missing controls in Phase 3+.
- `CameraXController` attempts to bind `Preview + ImageCapture + VideoCapture` together and falls back cleanly to `Preview + ImageCapture` if the device rejects 3 concurrent streams.
