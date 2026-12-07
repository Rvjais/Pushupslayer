# IRON ARENA (Pushups Slayer)

A competitive multiplayer fitness gaming platform built around real-time, camera-verified exercise battles—starting with push-ups on Android.

> **Privacy First:** Camera frames are processed strictly on-device with MediaPipe Pose Landmarker. Opponents never see your camera feed, and raw video is never uploaded or stored.

## Architecture

- **Mobile Client (`app/`):** Kotlin + Jetpack Compose (Material 3) with IRON ARENA dark-arena HUD tokens.
  - **KMP-Ready Core (`com.example.pushupsslayer.domain.*`):** Pure Kotlin models, joint-angle math, push-up state machine, form evaluation, and brand/match configs (zero `android.*` imports) so logic can move into a Kotlin Multiplatform `shared` module for iOS.
  - **On-Device Vision (`camera/`, `pose/`):** CameraX `ImageAnalysis` + MediaPipe `tasks-vision` `PoseLandmarker` (`pose_landmarker_lite.task`) running asynchronously on a background executor.
- **Planned Backend (`backend/`, blocked on local Rust/PostgreSQL setup):** Rust modular monolith (Axum, Tokio, SQLx, PostgreSQL, Argon2, JWT, native WebSockets).

See [ADR 001](docs/adr/001-kotlin-kmp-ready-camera-mediapipe.md) and [DEVELOPMENT_STATUS.md](DEVELOPMENT_STATUS.md) for current progress and environment blockers.

## Prerequisites & Build

### Android Client
- Android Studio / Gradle 9.6.0 (wrapper included)
- OpenJDK 17+ (verified with OpenJDK 25.0.5.1)
- Android SDK Platform 37 & Build Tools 36+

Build and run JVM unit tests:
```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

### Physical Device Testing (Recommended for Camera & Pose)
1. Enable Developer Options and USB Debugging on an Android phone (API 28+, required by MediaPipe `tasks-vision:1.3.0`).
2. Connect via USB and verify `adb devices` lists your device.
3. Deploy the debug APK from Android Studio or `./gradlew :app:installDebug`.
4. Position the phone **side-on** at floor/low-tripod height so shoulder, elbow, wrist, hip, knee, and ankle are visible in frame.
