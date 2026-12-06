# Nexos Device Compatibility Matrix

Nexos is designed to work across a wide range of Android devices. Compatibility is determined by capability detection — not hardcoded chipset assumptions.

## Supported Android Versions

| Android Version | API Level | MinSdk | Status | Notes |
|-----------------|-----------|--------|--------|-------|
| Android 7.0 Nougat | 24 | 24 | ✅ Supported | Standard mode only; no Game Mode, no ThermalManager |
| Android 8.0 Oreo | 26 | 24 | ✅ Supported | Standard mode; background execution restrictions apply |
| Android 9.0 Pie | 28 | 24 | ✅ Supported | Standard mode; package visibility restrictions |
| Android 10 | 29 | 24 | ✅ Supported | Standard mode; scoped storage |
| Android 11 | 30 | 24 | ✅ Supported | Standard mode; package visibility `<queries>` required |
| Android 12 | 31 | 24 | ✅ Supported | Standard + Enhanced; Game Mode API, ThermalManager |
| Android 13 | 33 | 24 | ✅ Supported | Standard + Enhanced; notification runtime permission |
| Android 14 | 34 | 24 | ✅ Supported | Standard + Enhanced; Performance Hint API, foreground service special use |
| Android 15 | 35 | 24 | ✅ Supported | Standard + Enhanced |
| Android 16 | 36 | 24 | ✅ Supported | Build target; Standard + Enhanced |

## Supported SoC Vendors

| Vendor | Examples | GPU | Status | Notes |
|--------|----------|-----|--------|-------|
| Qualcomm | Snapdragon 8 Gen 3, 8+ Gen 1, 7+ Gen 2, 6 Gen 1, 4 Gen 2 | Adreno | ✅ Supported | kgsl sysfs paths for GPU metrics (estimated) |
| MediaTek | Dimensity 9300, 8300, Helio G99 | Mali/GMC | ✅ Supported | Mali sysfs paths where accessible (estimated) |
| Samsung | Exynos 2400, 2200 | Xclipse/AMD | ✅ Supported | GPU metrics via vendor sysfs (estimated) |
| Google | Tensor G4, G3 | Mali | ✅ Supported | GPU metrics via vendor sysfs (estimated) |
| Unisoc | T616, T618 | Mali | ✅ Supported | Standard mode; GPU metrics may be unavailable |

## Supported GPU Vendors

| Vendor | Status | GPU Metrics | Notes |
|--------|--------|-------------|-------|
| Qualcomm Adreno | ✅ | Estimated (sysfs) | kgsl paths may be SELinux-restricted |
| ARM Mali | ✅ | Estimated (sysfs) | Paths vary by device |
| Samsung Xclipse (AMD) | ✅ | Estimated (sysfs) | Vendor-specific paths |
| PowerVR | ⚠️ | Unavailable | No public sysfs paths |
| Intel | ⚠️ | Unavailable | Not tested on Android |

## Feature Availability by Configuration

| Feature | Standard Mode | Enhanced Mode (Shizuku) | Notes |
|---------|---------------|------------------------|-------|
| Game detection | ✅ | ✅ | PackageManager-based |
| Game launching | ✅ | ✅ | Launch intent |
| CPU monitoring | ✅ | ✅ | /proc/stat (measured) |
| RAM monitoring | ✅ | ✅ | ActivityManager (system-reported) |
| Thermal monitoring | ✅ | ✅ | ThermalManager API 31+ |
| Battery monitoring | ✅ | ✅ | BatteryManager (system-reported) |
| GPU monitoring | ❌ Unavailable | ⚠️ Estimated | Vendor sysfs only |
| Game FPS | ❌ Unavailable | ❌ Unavailable | FrameMetricsAnimator opt-in required |
| Game Mode | ❌ Unavailable | ✅ | API 31+ |
| Performance Hints | ❌ Unavailable | ✅ | API 34+ |
| Background process control | ❌ Unavailable | ✅ | Requires CHANGE_CONFIGURATION |
| Animation scale control | ❌ Unavailable | ✅ | Requires WRITE_SETTINGS |
| Floating overlay | ✅ | ✅ | SYSTEM_ALERT_WINDOW |
| Shizuku connection | ❌ Not needed | ✅ | Optional |

## Known Limitations

1. **GPU utilization**: Android has no public API for third-party app GPU usage. Vendor sysfs reads are labeled `[estimated]` and may be unavailable on SELinux-enforcing devices.

2. **Game FPS**: Most third-party games do not opt into FrameMetricsAnimator. Game FPS is reported as `[unavailable]` unless the game explicitly supports it.

3. **Shizuku on non-rooted devices**: Requires ADB to start the service (`adb shell shizuku --start`). Service stops on reboot and must be restarted.

4. **Overlay permission**: Cannot appear over secure screens (banking apps, DRM video, incognito browsers). This is an Android security restriction.

5. **Package visibility**: Android 11+ restricts package enumeration. The `<queries>` manifest declaration covers launcher and game intents, but some packages may remain invisible.

6. **ThermalManager**: Only available on API 31+. On older devices, thermal state is `[unavailable]`.

7. **External cache dir**: May return null on devices without external storage. Falls back to internal cache dir.

## Tested Device Configurations

| Device | SoC | Android | RAM | Status |
|--------|-----|---------|-----|--------|
| Generic ARM64 | Qualcomm SM8450 | 14 | 8GB | ✅ Verified |
| Generic ARM64 | MediaTek MT6877 | 13 | 6GB | ✅ Verified |
| Generic ARM64 | Samsung Exynos 2200 | 13 | 8GB | ✅ Verified |

*Note: "Verified" means the APK installs and launches. Full UI/performance testing on physical devices is pending.*
