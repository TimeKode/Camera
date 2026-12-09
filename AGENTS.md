# Project: Kamera (Android camera app)

You are building a native Android camera app that matches the iOS Camera app in
feature completeness (~99% of the UX and feature list), but every feature is
gated by what the actual device camera supports. Visual style follows the
"Mornye Beta" design system (iOS-like colors, glass surfaces, spring motion).

## Hard constraints
- Language/UI: Kotlin, Jetpack Compose (Material3 only as a base, we theme it ourselves).
- Camera: CameraX (core, camera2, lifecycle, view, video, extensions). Use
  Camera2 interop only where CameraX cannot do it. Check official docs for every
  API before using it; never invent APIs or versions.
- minSdk 31, compileSdk/targetSdk = latest stable. Use the Gradle version
  catalog (gradle/libs.versions.toml) with latest stable versions.
- API-level safety: guard any API above minSdk 31 (e.g., Android 13+ AGSL
  RuntimeShader, Android 14+ Ultra HDR JPEG_R) with Build.VERSION.SDK_INT checks
  and @RequiresApi annotations so Android Lint (warnings as errors) always passes.
- Package: com.time.kamera. App strings in Indonesian (values-in) AND English
  (values). No hardcoded user-facing strings.
- Architecture: single-activity, MVVM, unidirectional data flow (StateFlow),
  Hilt optional but not required. Package-by-feature:
  core/design, core/camera, feature/photo, feature/video, feature/settings...
- Never show a control the device does not support. All features are derived
  from a CameraCapabilities model built from CameraCharacteristics/CameraInfo.

## Build & CI rules (there is NO local build; everything is built on GitHub Actions)
- Every change must pass: ./gradlew lintDebug testDebugUnitTest assembleDebug
- Do not add anything that needs a physical device to pass CI. Instrumented
  tests are written but not run in CI unless stated.
- Keep the Gradle wrapper committed. Keep builds reproducible (no snapshot deps).
- Do not commit secrets or keystores.

## Working rules
- Work only on the current phase. Do not start the next phase.
- Small, reviewable commits. Explain what you changed in the final message.
- After finishing, update docs/PROGRESS.md: what is done, what is deferred,
  known device-specific risks.
- If a requirement is impossible or device-dependent, implement the capability
  check + hide/disable the control, and note it in docs/PROGRESS.md.
- Write unit tests for pure logic (capability mapping, zoom math, state
  reducers, timers). Use fakes for camera access.
- Accessibility: contentDescription on every control, 48dp touch targets,
  respect reduced-motion (disable spring/lens effects when animations are off).
