# Masjid Mode

**Your Phone, Silent. Your Prayer, Undisturbed.**

Masjid Mode is an offline-first Android app intended to reduce phone-related distractions during salah. It can calculate prayer times, keep Waqt Start separate from locally entered Jamaat times, apply a selected Silent/Vibrate profile during a timed session, and restore the previous ringer state when the session ends.

> **Development status: Developer Preview.** The active implementation is on `development/core-foundation` and is under CI and device verification. The `main` branch and public preview release are not yet the completed automation release. Do not rely on this build as a safety-critical alarm or as a guarantee that every Android device will apply or restore sound mode at an exact time.

[![Android CI](https://github.com/Abusaeed-bd/Masjid-Mode/actions/workflows/android-ci.yml/badge.svg)](https://github.com/Abusaeed-bd/Masjid-Mode/actions/workflows/android-ci.yml)
[![Latest Preview](https://img.shields.io/github/v/release/Abusaeed-bd/Masjid-Mode?include_prereleases&label=latest%20preview)](https://github.com/Abusaeed-bd/Masjid-Mode/releases)

## Implemented in the development branch

- Kotlin, Jetpack Compose and Material 3 app with English/Bengali UI, light/dark theme, Home, Prayer, Mosques, Activity, Settings, Active Session and Automation Health screens.
- Local Room storage for prayer schedules, mosque records, sound sessions and automation events; DataStore for preferences.
- Adhan-based prayer-time calculation using saved coordinates, timezone, calculation method, Hanafi/Standard Asr choice, and configurable high-latitude rules.
- Separate Waqt Start and manually entered Jamaat Time, per-prayer trigger basis, signed start offset (up to 120 minutes early or late), duration and an editable per-prayer Silent/Vibrate profile.
- The Settings default sound profile is applied to all saved prayer schedules and future mosque-entry sessions; individual prayer profiles can then be customized in the Prayer editor.
- Exact-alarm-based prayer triggers and timed restoration alarms, with schedule re-planning after date/time, timezone, boot and app update events.
- Sound State Manager with overlapping session leases, original ringer-state capture, manual-change override protection, and a verified Notification Policy Access gate for Silent-mode transitions.
- Mosque registration using GPS coordinates and radius, generated mosque QR codes and scanner lookup, and NFC tag registration/reading while the app is in the foreground.
- GPS geofence entry/exit handling, local activity history, live active-session controls and automation-health checks.

## Important platform limitations

- Prayer automation requires a saved location, enabled automatic restoration, and Android exact-alarm access. Android can restrict exact alarms, background execution and geofence delivery.
- GPS geofence automation requires precise location and background location access (“Allow all the time”) on supported Android versions. Registration and transitions must be verified on physical devices.
- Google Code Scanner relies on Google Play services. NFC tag reading currently happens only while the app is open; a device without NFC cannot use that method.
- OEM battery optimizations may delay background work or location transitions. The app reports capability issues, but cannot override Android or manufacturer restrictions.
- Changing the ringer to or from Silent may require the user to grant Android Notification Policy Access; Vibrate-only mode can be used without that Silent transition. DND scheduling is not part of the MVP.
- Silent/Vibrate behavior and restoration must be tested on each target device.
- The project has not completed physical-device, multi-OEM, accessibility, privacy or Google Play policy testing. No Play Store release is available yet.

## Build and test

Toolchain pins: Android Gradle Plugin 9.5.3, Gradle 9.6.0, Kotlin 2.5.0, KSP 2.3.11, JDK 17, compile/target SDK 36, min SDK 29.

With Gradle 9.6.0 installed:

```bash
gradle --no-daemon :app:testDebugUnitTest :app:assembleDebug
```

The debug APK is created at `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions runs the same unit-test/build tasks for pull requests and uploads the APK as a workflow artifact when successful. See [Actions](https://github.com/Abusaeed-bd/Masjid-Mode/actions) and [Build Setup](docs/BUILD_SETUP.md).

## Privacy principles

- Local-first data storage; no account required for the MVP.
- Location is requested only for location-dependent features.
- Mosque records, schedules and activity history are stored on-device.
- The MVP does not upload mosque visits, prayer schedules or location history to a server.
- No subscription or advertising requirement is planned for the MVP.

## Project structure and docs

The `docs/` folder contains the product blueprint, SRS, technical specification, database schema, UI screen specification, UI/UX guidelines, user flows and build instructions.

## Roadmap

- [x] Public repository, license and product documentation.
- [x] Android Compose shell and bilingual UI.
- [x] Room/DataStore foundations and prayer calculation.
- [x] Prayer triggers, timed restoration and overlapping sound sessions.
- [x] Activity history and active-session controls.
- [x] GPS geofence, QR and foreground NFC integration foundations.
- [x] Live automation-health checks.
- [ ] Latest-branch CI green with unit tests and APK artifact.
- [ ] Physical-device testing across supported Android versions and OEMs.
- [ ] Permission onboarding refinement, accessibility and privacy review.
- [ ] Release signing, Play policy review and Google Play submission.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). The project is open source under Apache License 2.0.

## License

Apache License 2.0. See [LICENSE](LICENSE).
