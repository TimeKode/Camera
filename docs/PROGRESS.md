# Progress Log — Kamera

## Phase 0: Project Scaffold & CI — Done
- Created single-module Kotlin DSL Android project (`app`), package `com.time.kamera`, `minSdk 31`, `compileSdk 37`, `targetSdk 37`.
- Configured Gradle Version Catalog (`gradle/libs.versions.toml`), ktlint, Android Lint (`warningsAsErrors = true`), and GitHub Actions (`android.yml`, `release.yml`).

## Phase 1: Mornye Beta Design System — Done
- Built `core/design` tokens, `MornyeMotion` spring presets (`FiniteAnimationSpec`), `MornyeGlass` (Haze 2.2.0 + Android 13+ AGSL refraction), core components with dark/light previews, DataStore-backed `AppearanceSettingsScreen`, and `DesignGalleryScreen`.

## Phase 2: Camera Core & Capability Detection — Done
- Added `CAMERA` permission + `CameraPermissionScreen`, pure Kotlin `CameraCapabilities` + `CameraCapabilitiesMapper`, `CameraCapabilitiesInspector`, `CameraController` / `CameraXController`, `KameraWindowSizeClass`, and hidden `CapabilityDebugScreen` (Settings → long-press Version).

## Phase 3: Photo Mode (iOS Camera Core UI) — Done
- Built dark iOS-layout `PhotoModeScreen` with top controls, expandable extra drawer, pinch/chip/dial zoom, tap-to-focus + AE/AF lock + exposure drag, timer countdown, burst capture, grid & horizon level, Ultra HDR (`JPEG_R` API 34+), `androidx.exifinterface`, and `Pictures/Kamera` MediaStore saving.

## Phase 4: Video, Slo-mo & Time-lapse — Done
- Added `RECORD_AUDIO` permission requested on-demand when entering Video/Slo-mo or starting recording; declining microphone still allows silent video recording with a visible muted mic chip.
- Expanded `GlassCapsuleTabBar` mode switcher with capability-gated modes: `Photo`, `Video`, `Slo-mo` (only shown when hardware reports `CONSTRAINED_HIGH_SPEED` >= 120fps profiles), and `Time-lapse`.
- Implemented CameraX `VideoCapture<Recorder>` recording saved to `Movies/Kamera` via `MediaStoreOutputOptions`:
  - Capability-gated resolution (`720p`/`1080p`/`4K`) and FPS (`24`/`30`/`60`) selectors.
  - Video + preview stabilization toggle (when supported) and 10-bit HLG HDR toggle (when supported).
  - Continuous torch toggle, live red/amber recording timer pill, pause/resume, live audio mute toggle, volume keys start/stop, `FLAG_KEEP_SCREEN_ON` while recording, and concurrent photo snapshot while recording (when the device supports 3-stream binding).
- Implemented `Slo-mo` mode using detected high-speed profiles with automatic fallback to standard video binding if a specific OEM rejects high-speed CameraX ranges.
- Implemented `Time-lapse` mode via `ImageAnalysis` + `TimeLapseVideoEncoder` (`MediaCodec` AVC + `MediaMuxer` → `Movies/Kamera`), supporting `Auto` (iOS-style dynamic interval scaling) and manual intervals (`0.5s`, `1s`, `2s`, `5s`) plus real-time `elapsed → output` timer readout.
- Upgraded `PhotoMediaStore` to query latest photo OR video across `Pictures/Kamera` and `Movies/Kamera` and display a play-badge on video thumbnails.
- Added unit tests: `VideoConfigMapperTest`, `RecordingTimerFormatterTest`, `RecordingStateMachineTest`.

## Planned Remaining Phases
- **Phase 5:** Additional Modes Part 1 — Portrait (BOKEH/segmentation), Pro/RAW (`.dng` + manual controls), Square mode.
- **Phase 6:** Additional Modes Part 2 — Panorama, Live Photo approximation, QR scanner, Photographic Styles.
- **Phase 7:** Built-in MediaStore/Media3 Gallery viewer & full Camera Settings (including opt-in Location EXIF tags).
- **Phase 8:** Hardening, Baseline Profile, R8/ProGuard release verification, thermal/low-RAM handling, foldables tabletop mode.
- **Phase 9:** RAW → iOS-style `.heic` (`androidx.heifwriter`) & color science / LUT tone pipeline.
- **Phase 10:** Full UI overhaul & custom extra features.

## Known Risks / Notes
- Devices without Camera2 `CONSTRAINED_HIGH_SPEED` >= 120fps profiles automatically hide the `Slo-mo` tab.
- True slow-motion playback speed metadata (`capture-rate` / 30fps playback remux) varies by OEM when using standard CameraX `Recorder`; `Slo-mo` requests the highest supported high-speed FPS range and falls back cleanly if rejected.
- Concurrent photo snapshot during video recording is automatically hidden on devices that reject simultaneous `Preview + VideoCapture + ImageCapture` binding.
