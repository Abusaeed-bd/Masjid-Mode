# Masjid Mode

**Your Phone, Silent. Your Prayer, Undisturbed.**

Masjid Mode is an Android application designed to reduce phone-related distractions during salah by automatically applying a selected sound profile during prayer windows and mosque visits, then restoring the previous state safely.

> **Project status: Work in Progress — foundation build.** The repository contains initial product documentation and a Jetpack Compose app shell. Prayer scheduling and device automation are not implemented yet.

## Vision

Help Muslims maintain a quieter, more respectful prayer environment through reliable, transparent, privacy-conscious phone automation.

## Planned MVP

- Prayer-time automation using location-based calculation and/or manually configured schedules.
- Separate **Waqt Start** and **Jamaat Time** values for each prayer.
- User-selectable trigger basis: Waqt Start or Jamaat Time, with configurable lead/offset.
- Mosque detection through GPS geofences, QR codes, and NFC tags.
- Silent and Vibrate sound profiles; advanced Do Not Disturb support may follow.
- Duration-based restoration with safe handling of overlapping prayer and mosque sessions.
- Offline-first operation; no mandatory account, subscription, or advertising in the MVP.
- Automation health, permission status, and event history.

## Current implementation status

### Available in the repository
- Kotlin / Jetpack Compose Android application module.
- Connected Home, Prayer, Mosques, Activity, and Settings navigation.
- Secondary Active Session and Automation Health screens.
- English / Bengali language switch and Light / Dark theme switch.
- Prayer editor with separate Waqt Start and Jamaat Time, trigger basis, and duration controls.
- Mosque add/remove UI with GPS, QR, and NFC method selection.
- Reusable Material 3 components and a green / warm-neutral design system.
- GitHub Actions workflow for Android debug-build validation.

### Not implemented yet
- Prayer time calculation or persistent schedule storage.
- Manual Waqt/Jamaat schedule editing.
- Alarm scheduling and restoration.
- Sound State Manager and session/lease coordination.
- GPS geofencing, QR scanning, and NFC registration.
- Permission onboarding, automation health diagnostics, and event history.

The current app shell does not request automation permissions or change the phone's ringer mode.

## Platform and technology

- Android first
- Kotlin, Jetpack Compose, Material 3
- MVVM with Clean Architecture
- Room and DataStore planned for local persistence
- Hilt planned for dependency injection
- AlarmManager for time-sensitive triggers; WorkManager for deferrable maintenance
- Google Play Services Geofencing, ML Kit barcode scanning, Android NFC APIs

Initial build configuration:
- Android Gradle Plugin 9.5.3
- Gradle 9.6.0
- Kotlin / Compose Compiler plugin 2.5.0
- Jetpack Compose BOM 2026.06.01
- compileSdk 36, targetSdk 36, minSdk 29
- JDK 17

See [Android Build Setup](docs/BUILD_SETUP.md) before building locally. The screen-level behavior is documented in [UI Screen Specification](docs/UI_SCREEN_SPEC.md).

## Documentation

| Document | Description |
|---|---|
| [Project Blueprint](docs/PROJECT_BLUEPRINT.md) | Goals, scope, phases, and delivery plan |
| [Software Requirements (SRS)](docs/SRS.md) | Functional and non-functional requirements |
| [Technical Specification](docs/TECHNICAL_SPECIFICATION.md) | Architecture, Android components, permissions, and runtime behavior |
| [Database Schema](docs/DATABASE_SCHEMA.md) | Local data model and relationships |
| [UI/UX Guidelines](docs/UI_UX_GUIDELINES.md) | Design system and screen-level requirements |
| [User Flows](docs/USER_FLOWS.md) | Main user journeys and edge cases |
| [Android Build Setup](docs/BUILD_SETUP.md) | Toolchain and build instructions |
| [Contributing](CONTRIBUTING.md) | How to contribute |

## Privacy principles

- Local-first data storage.
- Collect location only for features the user enables and explain why it is needed.
- Do not transmit mosque visits, prayer schedules, or location history to a server in the MVP.
- No account is required for core functionality.
- Provide clear controls to disable automation and remove locally stored data.

## Roadmap

1. [x] Create public repository and foundational documentation.
2. [x] Add Android project structure and initial Compose navigation shell.
3. [ ] Finalize visual design system and detailed screen behavior.
4. [ ] Implement prayer schedules, calculation settings, and local Jamaat overrides.
5. [ ] Implement Sound State Manager and safe restoration.
6. [ ] Implement mosque GPS, QR, and NFC detection.
7. [ ] Add permission onboarding, history, and automation health.
8. [ ] Device testing, accessibility, privacy review, and release preparation.

## License

This project is licensed under the [Apache License 2.0](LICENSE).

## Disclaimer

Masjid Mode is an assistive automation tool. Android version, device manufacturer policies, permission state, battery restrictions, alarms, and user actions can affect execution. The app must clearly report limitations and must never promise that a phone will always become silent in every circumstance.
