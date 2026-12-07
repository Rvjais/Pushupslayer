# Development Status — IRON ARENA (`PushupsSlayer`)

Last updated: 2026-12-07

## Environment Blockers (Action Required for Full Stack)
- **Rust toolchain (`rustc` / `cargo`):** Not installed on this workstation. `backend/` cannot be compiled or tested locally until Rust (`rustup`) is installed.
- **PostgreSQL / Docker (`psql` / `docker`):** Not installed on this workstation. Local database migrations and integration tests require PostgreSQL or Docker Compose.
- **Physical Android device:** No device currently attached via `adb`. CameraX + MediaPipe pose accuracy, FPS, and thermals must be verified on real hardware (emulator cannot validate real push-ups).

---

## Phased Checklist

### Phase 0 — Repository Inspection & Technical Proof
- [x] Inspect repository, installed toolchains, and Android build readiness
- [x] Select Kotlin + Jetpack Compose (KMP-ready domain architecture) + Rust backend
- [x] Write ADR 001 ([docs/adr/001-kotlin-kmp-ready-camera-mediapipe.md](docs/adr/001-kotlin-kmp-ready-camera-mediapipe.md))
- [x] Bundle MediaPipe `pose_landmarker_lite.task` asset and configure CameraX + `tasks-vision`
- [ ] Verify live CameraX + MediaPipe pose inference FPS & accuracy on a physical Android phone

### Phase 1 — App and Backend Foundation
- [x] Apply IRON ARENA color tokens, tabular typography, and dark edge-to-edge theme
- [x] Implement onboarding/auth screens with real backend health check & honest offline status
- [x] Implement 5-destination bottom navigation (`Arena`, `Compete`, `Community`, `Leaderboard`, `Profile`)
- [x] Build Arena home dashboard shell (clearly labeling placeholder/demo preview items)
- [ ] Initialize Rust Axum + Tokio + SQLx backend (`backend/`) — *blocked on `cargo` & PostgreSQL*
- [ ] PostgreSQL migrations & `/auth/register`, `/auth/login`, `/auth/refresh`, `/users/me` — *blocked*

### Phase 2 — Camera & Push-up Detection
- [x] Camera permission explanation & denied/unavailable fallback flow
- [x] Pure-Kotlin `PushUpStateMachine` (`READY -> DESCENDING -> BOTTOM -> ASCENDING -> VALID_REP`) with hysteresis, cooldown, EMA smoothing, and prioritized `FormCue`
- [x] JVM unit tests with synthetic landmark sequences (`PushUpStateMachineTest`)
- [x] Live CameraX preview + Compose `Canvas` skeleton overlay + live rep counter + form cues
- [ ] Real-device calibration & threshold validation across users/lighting/angles

### Phase 3 — One-on-One Multiplayer (Pending Backend)
- [ ] Matchmaking queue & friend challenge endpoints
- [ ] WebSocket match room, ready check, synchronized countdown
- [ ] Live battle screen with moving battle bar wired to server-validated rep events
- [ ] Disconnect/reconnect handling & match result persistence

### Phase 4 — Friends & Group Communities (Pending Backend)
- [ ] User search, friend requests, friend profiles, block/report
- [ ] Group discovery, creation, membership, real-time group chat & moderation

### Phase 5 — Gamification & Leaderboards (Pending Backend)
- [ ] Idempotent XP, levels, streaks, achievements, daily challenges, and leaderboards

### Phase 6 — Release Readiness
- [ ] Security/privacy audit, performance profiling, accessibility review, store assets, iOS KMP integration
