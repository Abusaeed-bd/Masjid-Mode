# Android Build Setup

## Toolchain baseline

The project currently pins:

- Android Gradle Plugin: 9.5.3
- Gradle: 9.6.0
- Kotlin / Compose Compiler Gradle plugin: 2.5.0
- Kotlin Symbol Processing (KSP): 2.3.11
- Compose BOM: 2026.06.01
- Room: 2.8.5
- DataStore: 1.3.0
- Adhan: 1.2.1
- Google Play Services Location: 21.4.0
- Google Play Services Code Scanner: 16.1.0
- ZXing Core: 3.5.4
- compileSdk 36, targetSdk 36, minSdk 29
- JDK 17

The actual build configuration in `gradle/libs.versions.toml` and `app/build.gradle.kts` is authoritative. Install Android SDK Platform 36 and Build Tools 36.0.0.

## Open the project

1. Clone the repository and check out `development/core-foundation` for the current implementation.
2. Open the repository root in Android Studio.
3. Use an Android Studio release compatible with the pinned Android Gradle Plugin and JDK 17.
4. Install Android SDK Platform 36 and Build Tools 36.0.0 when prompted.
5. Sync Gradle, then run the `app` configuration on an Android 10+ emulator/device.

## Build from command line

The repository currently uses the system Gradle installation in CI. Install Gradle 9.6.0 and run:

```bash
gradle --no-daemon :app:assembleDebug
```

On Windows PowerShell:

```powershell
gradle --no-daemon :app:assembleDebug
```

## Run unit tests

```bash
gradle --no-daemon :app:testDebugUnitTest
```

Run both unit tests and assemble the debug APK:

```bash
gradle --no-daemon :app:testDebugUnitTest :app:assembleDebug
```

The APK is written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

GitHub Actions performs both tasks for pull requests and uploads the APK as a downloadable workflow artifact when successful.

## Current implementation notes

The development branch contains local prayer calculation and schedule storage, AlarmManager prayer and restoration scheduling, a session-based sound-state engine, activity/session UI, GPS geofence registration and transitions, Google Play Services QR scanning, and foreground NFC tag reading.

This does not mean field validation is complete. Background geofence delivery, exact alarms, ringer changes/restoration, NFC hardware and OEM battery restrictions require physical-device tests. Google Play policy and target API requirements must be checked again before publication.

## Permission setup during testing

- Prayer automation: saved location, automatic restore enabled, and exact-alarm access.
- GPS mosque detection: precise location and background location access where required by Android.
- QR scanning: Google Play services must be available and the scanner module may need to download.
- NFC: an NFC-capable device with NFC enabled; reading is currently foreground-only.
- DND: not implemented in the MVP.

Always test denied, revoked and unavailable permission paths. Do not enable automatic silencing on a device until restoration has been verified manually.

## Before a public release

- Run unit and instrumented tests.
- Test Silent and Vibrate application/restoration and manual override on physical devices.
- Test overlapping prayer/mosque sessions, duplicate geofence events, reboot and timezone changes.
- Test location, exact-alarm, Google Play Services and NFC permission/hardware edge cases.
- Review accessibility, privacy disclosures, Google Play permissions policy and release signing.
