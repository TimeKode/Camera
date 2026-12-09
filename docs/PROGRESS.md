# Progress Log — Kamera

## Phase 0: Project Scaffold & CI — Done
- Created single-module Kotlin DSL Android project (`app`), package `com.time.kamera`, `minSdk 31`, `compileSdk 37`, `targetSdk 37`.
- Configured Gradle Version Catalog (`gradle/libs.versions.toml`) with AGP 9.5.3 (built-in Kotlin), Kotlin/Compose plugin 2.4.21, Compose BOM 2026.09.00, CameraX 1.6.2 (core, camera2, lifecycle, view, video, extensions), and ktlint 15.0.0.
- Configured Android Lint (`warningsAsErrors = true` with `app/lint.xml` ignoring version-bump noise).
- Added edge-to-edge black placeholder Compose screen in `MainActivity` with English (`values`) and Indonesian (`values-in`) string resources and adaptive launcher icon.
- Added `.github/workflows/android.yml` (CI + auto Gradle wrapper generation if `gradle-wrapper.jar` is absent) and `.github/workflows/release.yml` (signed APK & AAB on `v*` tags with unsigned fallback).
- Added `SanityUnitTest` so `testDebugUnitTest` executes cleanly.

## Deferred to Next Phases
- Phase 1: Mornye Beta design system (`core/design`), Appearance settings, component gallery.
- Phase 2+: Camera permissions, `CameraCapabilities`, `CameraController`, viewfinder modes, gallery viewer, hardening.

## Known Risks / Notes
- `gradle-wrapper.jar` is generated dynamically in CI if not committed yet; after the first CI run or local `gradle wrapper`, you can optionally commit `gradlew`, `gradlew.bat`, and `gradle/wrapper/gradle-wrapper.jar`.
- `ktlint` is enabled in CI; any formatting issue will fail `ktlintCheck` before build.
