# Android Build Setup

## Toolchain

- JDK 17
- Android SDK platform 36
- Android Build Tools 36.0.0
- Gradle 9.6.0
- Android Gradle Plugin 9.5.3
- Kotlin / Compose Compiler plugin 2.5.0

## Build

```bash
gradle --no-daemon :app:assembleDebug
```

## Tests

```bash
gradle --no-daemon :app:testDebugUnitTest
```

## Prayer calculation library

The project uses Adhan Kotlin `com.batoulapps.adhan:adhan2:0.0.7` for offline astronomical prayer-time calculation (MIT license). Its adapter is in `service/prayer/AdhanPrayerCalculator.kt`.
