# ADR 001: Kotlin (KMP-Ready) Mobile Client & On-Device CameraX + MediaPipe Pose Architecture

**Status:** Accepted  
**Date:** 2026-12-07  
**Working Product Name:** IRON ARENA (configurable via `BrandConfig` / string resources)

## Context

IRON ARENA requires low-latency, privacy-preserving on-device pose estimation for competitive push-up matches, targeting Android first and architected for future iOS expansion. The master brief originally suggested React Native + TypeScript, while the active workspace (`PushupsSlayer`) is a native Kotlin + Jetpack Compose Android Studio project.

Additionally, local environment inspection showed:
- Android Studio + Gradle 9.6.0 + AGP 9.5.3 + Kotlin 2.2.10 + OpenJDK 25.0.5.1 are ready and `:app:assembleDebug` succeeds.
- Android NDK, `rustc`/`cargo`, `docker`, and `psql` are not yet installed on this workstation.

## Decision

1. **Mobile Client Language & UI:** Build the Android client natively in **Kotlin + Jetpack Compose** using Material 3 and the IRON ARENA dark-arena design tokens.
2. **KMP-Ready Architecture:** Keep all non-Android core logic—pose domain models, joint-angle math, push-up state machine, form evaluation rules, and API/match contracts—strictly in pure Kotlin packages (`com.example.pushupsslayer.domain.*`) with **zero `android.*` imports**, behind platform interfaces (`PoseLandmarkerEngine`), so they can move cleanly into a Kotlin Multiplatform `shared` module when adding the iOS target (built on macOS/Xcode with AVFoundation + MediaPipe iOS).
3. **Camera & Pose Inference Pipeline:** Use **CameraX (`1.7.0`)** (`PreviewView` + `ImageAnalysis` with `STRATEGY_KEEP_ONLY_LATEST` and `OUTPUT_IMAGE_FORMAT_RGBA_8888`) feeding **MediaPipe `tasks-vision` (`1.3.0`) `PoseLandmarker`** in `RunningMode.LIVE_STREAM` with the bundled `pose_landmarker_lite.task` asset on a dedicated single-thread background executor.
4. **Privacy Boundary:** All camera frames remain on-device. Raw frames are never uploaded, stored, or streamed to opponents or the backend. Only rep events and summary metadata will be transmitted over WebSockets/HTTP once the Rust backend is running.
5. **Backend Plan:** Keep the **Rust (Axum + Tokio + SQLx + PostgreSQL)** modular monolith design per the master brief, decoupled via explicit REST/WebSocket contracts.

## Risks & Mitigations

| Risk | Mitigation |
|---|---|
| Side-on push-up occlusion of far-side limbs | Select the higher-visibility side (left vs. right) per frame or blend when both exceed confidence threshold; require minimum visibility across shoulder/elbow/wrist/hip/ankle. |
| Frame allocation & GC stutter on mid-range phones | Reuse rotation/mirroring `Bitmap` buffers where possible, keep inference on a dedicated single-thread executor, and use `STRATEGY_KEEP_ONLY_LATEST`. |
| Front vs. rear camera orientation & mirroring | Normalize sensor rotation (`imageProxy.imageInfo.rotationDegrees`) and horizontal mirroring before landmark extraction and skeleton overlay projection. |
| Landmark jitter causing double-counted reps | Use exponential moving average (EMA) smoothing, elbow-angle hysteresis (top vs. bottom thresholds), and a minimum rep cooldown. |
| iOS compilation cannot run on Windows | Isolate pure Kotlin domain/CV logic for `commonTest` execution on Windows; defer iOS build/AVFoundation wrapper to macOS + Xcode in Phase 6. |
| Release build R8 stripping of MediaPipe JNI classes | Maintain explicit keep rules in `app/src/main/keepRules/rules.keep` and verify release builds on hardware. |
