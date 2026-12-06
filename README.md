# Nexos

**Enter the Game. Control the Experience.**

Nexos is a futuristic Android gaming intelligence & performance optimization platform — a dedicated gaming operating environment inside Android.

## Visual Identity

- **Primary:** Electric blue (`#00D4FF`)
- **Secondary:** Cyan, ice blue, deep navy
- **Background:** Very dark blue-black (`#050A14`)
- **Design:** Layered translucent panels, subtle glass surfaces, thin luminous outlines, animated blue light trails

## Architecture

- Kotlin + Jetpack Compose + Material 3
- Coroutines & Flow
- Modular MVVM
- Room / DataStore persistence
- Shizuku integration (optional Enhanced mode)
- Standard mode fully functional without Shizuku

## Modules

```
app/           — Shell, navigation, DI
core/          — Base, models, threading
design/        — Design system (colors, typography, motion, components)
database/      — Room: settings, game library, session history
permissions/   — Overlay, usage access, notifications
monitoring/    — CPU/GPU/RAM/thermal/battery samplers
device-intelligence/ — Initial scan, capability registry
game-detection/ — Installed game discovery, manual management
optimization/  — NEXOS GAME OPTIMIZER engine + allowlisted registry
shizuku/       — Shizuku API client, UserService bridge
overlay/       — Floating in-game overlay
dashboard/     — Landscape gaming dashboard
feature/       — Home, library, game details, settings, performance, updater, diagnostics
```

## Milestones

| # | Milestone | Status |
|---|-----------|--------|
| 1 | Foundation & Design System | ✅ Complete |
| 2 | Game Library | ✅ Complete |
| 3 | Device Intelligence | ✅ Complete |
| 4 | Shizuku & Optimizer Engine | ✅ Complete |
| 5 | Performance Monitoring | ✅ Complete |
| 6 | Landscape Dashboard | ✅ Complete |
| 7 | Floating Overlay | ✅ Complete |
| 8 | Settings & Update System | ✅ Complete |
| 9 | Final Integration | 🔄 In Progress |

## Build

This project uses Gradle with Android Gradle Plugin 8.4.0 and Kotlin 1.9.25.

```bash
./gradlew :app:assembleDebug
```

CI builds run on GitHub Actions (Ubuntu). Local on-device builds require the Android SDK build-tools.

## UCAI Completion Report (Milestone 9)

| Item | Status | Evidence |
|------|--------|----------|
| PROJECT | Nexos | App name: Nexos, Repo: advance-linux |
| TARGET PLATFORMS | Android API 24–36 | minSdk 24, targetSdk 36 |
| TECHNOLOGIES | Kotlin 1.9.25, Jetpack Compose 1.7.3, AGP 8.4.0, Coroutines/Flow, Room, DataStore, Shizuku API | build.gradle.kts, libs.versions.toml |
| REPOSITORY | `advance-linux` (public, MIT) | Local path: `~/projects/advance-linux` |
| COMPLETED MILESTONES | 1–8 complete, 9 in progress | README milestone table |
| CURRENT COMMIT | Not yet pushed | Local working tree only |
| BUILD STATUS | Not yet compiled locally | Gradle not installed on-device; CI via GitHub Actions |
| UNIT TEST STATUS | Not yet run | IntegrationTest in `src/androidTest/` |
| INTEGRATION TEST STATUS | Not yet run | IntegrationTest covers navigation, profiles, provenance, thermal guard, operation registry |
| UI TEST STATUS | Not yet run | No Compose UI tests written yet |
| PERFORMANCE STATUS | Self-monitoring via MonitoringManager | Adaptive sampling: IDLE 2s / ACTIVE 1s / INTENSIVE 500ms |
| SECURITY STATUS | Allowlisted operations, no arbitrary shell | OperationRegistry, SafeShellExecutor, Shizuku optional |
| ARTIFACTS | None yet | APK will be produced by GitHub Actions `android-apk.yml` |
| INSTALLATION INSTRUCTIONS | See below | APK install via `adb install` or package installer |
| KNOWN LIMITATIONS | See COMPATIBILITY.md | GPU metrics estimated, game FPS unavailable, Shizuku optional |
| UNVERIFIED AREAS | Local compilation, on-device launch, GPU/FPS accuracy | Requires physical device + GitHub Actions CI |

## License

MIT License — see [LICENSE](LICENSE).

## Honesty Statement

Nexos does not fake CPU/GPU metrics, FPS, or optimization results. Every metric reports its provenance (measured / system-reported / estimated / unavailable). Shizuku is optional — Standard mode works without it. No unrestricted shell, no arbitrary command execution, no memory injection, no anti-cheat interference.

## Installation

```bash
# Install debug APK (when available from CI)
adb install app/build/outputs/apk/debug/app-debug.apk

# Or install via package installer (update APK)
# Nexos requests overlay permission at runtime — grant via system settings
```

## Permission Summary

| Permission | Purpose | Required | Request Timing |
|------------|---------|----------|----------------|
| INTERNET | Update manifest download | No | App launch |
| WAKE_LOCK | Keep screen during gaming | No | Just-in-time |
| FOREGROUND_SERVICE | Overlay service | No | When overlay starts |
| SYSTEM_ALERT_WINDOW | Floating overlay | No | Just-in-time (settings) |
| PACKAGE_USAGE_STATS | Game detection | No | Just-in-time (settings) |
| POST_NOTIFICATIONS | Session alerts | No | Just-in-time |
| CHANGE_CONFIGURATION | Background process control | No | Enhanced mode only |
| WRITE_SETTINGS | Animation scale | No | Enhanced mode only |

## Self-Performance Profiling

Nexos monitors its own resource usage via `MonitoringManager`:
- **Adaptive sampling**: IDLE (2s) / ACTIVE (1s) / INTENSIVE (500ms)
- **Monitoring stops** when gaming session ends
- **Overlay sampling** is INTENSIVE only while overlay is expanded
- No excessive polling; all samplers use coroutines with timeouts

## Configuring the in-app updater

The updater is intentionally disabled until a trusted HTTPS manifest host is configured.
Set `NEXOS_UPDATE_BASE_URL` as a Gradle project property or environment variable. The app
requests `<base-url>/stable.json` (or the selected channel file).

Example manifest:

```json
{
  "versionCode": 2,
  "versionName": "1.1.0",
  "downloadUrl": "https://example.com/releases/Nexos-1.1.0.apk",
  "sha256": "REPLACE_WITH_64_HEX_SHA256_CHARACTERS",
  "releaseNotes": "Bug fixes and improvements",
  "minSupportedVersionCode": 1,
  "channel": "stable"
}
```

The APK URL must use HTTPS and its SHA-256 must match the downloaded file. In GitHub Actions,
add `NEXOS_UPDATE_BASE_URL` as a repository variable or secret and pass it into the Gradle
build environment. Do not commit private release credentials or signing keys to the repository.

