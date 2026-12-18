# Masjid Mode

**Your Phone, Silent. Your Prayer, Undisturbed.**

Masjid Mode is an Android application designed to reduce phone-related distractions during salah by automatically switching the device to a user-selected sound profile during prayer windows and when entering a mosque.

> **Project status: Work in Progress — early planning / foundation.** Features described in the documentation are planned requirements, not claims of already implemented functionality.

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

## Platform and technology

- Android first
- Kotlin, Jetpack Compose
- MVVM with Clean Architecture
- Room, DataStore, Hilt
- AlarmManager for time-sensitive triggers; WorkManager for deferrable maintenance
- Google Play Services Geofencing, ML Kit barcode scanning, Android NFC APIs

Exact Android SDK levels, dependencies, and store-target requirements will be confirmed during implementation and release preparation.

## Documentation

| Document | Description |
|---|---|
| [Project Blueprint](docs/PROJECT_BLUEPRINT.md) | Goals, scope, phases, and delivery plan |
| [Software Requirements (SRS)](docs/SRS.md) | Functional and non-functional requirements |
| [Technical Specification](docs/TECHNICAL_SPECIFICATION.md) | Architecture, Android components, permissions, and runtime behavior |
| [Database Schema](docs/DATABASE_SCHEMA.md) | Local data model and relationships |
| [UI/UX Guidelines](docs/UI_UX_GUIDELINES.md) | Design system and screen-level requirements |
| [User Flows](docs/USER_FLOWS.md) | Main user journeys and edge cases |
| [Contributing](CONTRIBUTING.md) | How to contribute |

## Privacy principles

- Local-first data storage.
- Collect location only for features the user enables and explain why it is needed.
- Do not transmit mosque visits, prayer schedules, or location history to a server in the MVP.
- No account is required for core functionality.
- Provide clear controls to disable automation and remove locally stored data.

## Getting started

The Android application module is under active development. Build instructions will be added once the Gradle project and initial app shell are committed.

## Roadmap

1. [x] Create public repository and foundational documentation.
2. [ ] Finalize screen flows and visual design system.
3. [ ] Create Android project skeleton and navigation shell.
4. [ ] Implement prayer schedules and calculation settings.
5. [ ] Implement sound-state/session manager.
6. [ ] Implement mosque GPS, QR, and NFC detection.
7. [ ] Device testing, accessibility, privacy review, and release preparation.

## License

This project is licensed under the [Apache License 2.0](LICENSE).

## Disclaimer

Masjid Mode is an assistive automation tool. Android version, device manufacturer policies, permission state, battery restrictions, alarms, and user actions can affect execution. The app must clearly report limitations and must never promise that a phone will always become silent in every circumstance.
