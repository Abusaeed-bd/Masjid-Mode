# Masjid Mode

**Your Phone, Silent. Your Prayer, Undisturbed.**

Masjid Mode is an Android application designed to reduce phone-related distractions during salah by automatically applying a selected sound profile during prayer windows and mosque visits, then restoring the previous state safely.

> **Project status: UI Preview — automation is not implemented yet.** This release is for on-device testing of the bilingual interface, navigation, theme, and live Gregorian/Hijri date display. It does not change your phone's sound settings.

[![Android CI](https://github.com/Abusaeed-bd/Masjid-Mode/actions/workflows/android-ci.yml/badge.svg)](https://github.com/Abusaeed-bd/Masjid-Mode/actions/workflows/android-ci.yml)
[![Latest Preview](https://img.shields.io/github/v/release/Abusaeed-bd/Masjid-Mode?include_prereleases&label=latest%20preview)](https://github.com/Abusaeed-bd/Masjid-Mode/releases)

## Planned MVP

- Prayer-time automation using location-based calculation and/or manually configured schedules.
- Separate Waqt Start and Jamaat Time values for each prayer.
- GPS geofences, QR codes, and NFC mosque detection.
- Silent and Vibrate profiles with safe restoration.
- Offline-first operation; no mandatory account, subscription, or ads in the MVP.
- Automation health and activity history.

## Included in the preview APK

- Kotlin / Jetpack Compose Android app.
- Home, Prayer, Mosques, Activity, Settings, Active Session, and Automation Health screens.
- English / Bengali language switch and Light / Dark theme switch.
- Light mint/cream glassmorphism visual design.
- Live Gregorian date and English weekday.
- Live Hijri date and Arabic weekday using Android's Hijrah calendar data.
- Prayer editor and mosque add/remove UI demonstrations (in-memory only).

## Not implemented yet

- Prayer-time calculation or persistent schedule storage.
- Alarm scheduling and sound restoration.
- Sound State Manager and overlapping-session coordination.
- GPS geofencing, QR scanning, NFC registration, and permission onboarding.

**Important:** This preview does not request automation permissions and does not silence, vibrate, or otherwise modify the phone's ringer mode.

## Download the Android preview

Open [GitHub Releases](https://github.com/Abusaeed-bd/Masjid-Mode/releases) and download app-debug.apk from the latest Masjid Mode Preview release. On Android, allow installation from the browser or file manager when prompted. This is a debug-signed test build, not a Play Store release.

## Platform and technology

Kotlin, Jetpack Compose, Material 3, Android minSdk 29, targetSdk 36, compileSdk 36, JDK 17.

See the docs folder for the SRS, project blueprint, technical specification, database schema, UI/UX guidelines, user flows, and build setup.

## Privacy principles

- Local-first data storage.
- Collect location only for features the user enables and explain why it is needed.
- No server transmission of mosque visits, prayer schedules, or location history in the MVP.
- No account required for core functionality.

## Roadmap

1. [x] Public repository and foundational documentation.
2. [x] Android project structure and Compose navigation.
3. [x] Bilingual UI preview, lighter glassmorphism theme, and dual date bar.
4. [ ] Prayer schedules, calculation settings, and local Jamaat overrides.
5. [ ] Sound State Manager and safe restoration.
6. [ ] GPS, QR, and NFC mosque detection.
7. [ ] Permission onboarding, history, and automation health.
8. [ ] Device testing, accessibility, privacy review, and release preparation.

## License

Apache License 2.0.
