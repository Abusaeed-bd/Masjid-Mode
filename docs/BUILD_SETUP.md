# Android Build Setup

## Toolchain baseline

The starter project is configured with:
- Android Gradle Plugin 9.5.3
- Gradle 9.6.0
- Kotlin / Compose Compiler Gradle plugin 2.5.0
- Jetpack Compose BOM 2026.06.01 (stable Compose 1.11 baseline for API 36)
- Jetpack Compose BOM 2026.12.00
- compileSdk 36, targetSdk 36, minSdk 29
- JDK 17

These are the initial project pins, not a promise that every local Android Studio installation is compatible. Use an Android Studio release that supports AGP 9.5.x and install Android SDK Platform 37.

## Open the project

1. Clone the repository.
2. Open the repository root in Android Studio.
3. Allow Gradle sync and install missing SDK components when prompted. Install Android SDK Platform 36 and Build Tools 36.0.0.
4. Select the `app` run configuration and launch on an Android 10+ emulator or device.

## Continuous integration

A GitHub Actions workflow at `.github/workflows/android-ci.yml` installs JDK 17, Android SDK Platform 37, and Gradle 9.6.0, then runs `:app:assembleDebug` on pushes to `main` and pull requests.

## Build from command line

Once the Gradle Wrapper files are present, use:

```bash
./gradlew :app:assembleDebug
```

On Windows:

```powershell
.\gradlew.bat :app:assembleDebug
```

If the wrapper is not yet present, install Gradle 9.6.0 locally and run:

```bash
gradle :app:assembleDebug
```

## Current implementation status

The first Android commit is a Compose navigation and visual foundation only. Prayer calculations, Room persistence, alarm scheduling, sound-state management, geofencing, QR scanning, and NFC integration are not implemented yet. The app does not request automation permissions or change the phone's ringer mode.

## Before a public release

Re-check the current Android Gradle Plugin / Gradle / JDK compatibility matrix and Google Play target API requirements. Run unit, instrumented, and physical-device tests across supported Android versions and OEMs.
