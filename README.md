# Masjid Mode

**Your Phone, Silent. Your Prayer, Undisturbed.**

Masjid Mode is an Android application designed to reduce phone-related distractions during salah by applying a selected sound profile during prayer windows and mosque visits, then restoring the previous state safely.

> **Project status: Development Preview.** The Compose interface is available. Core prayer calculation, local schedule storage, and the sound-session foundation are being implemented; full prayer activation and mosque detection are not complete yet.

## Current implementation

- Kotlin / Jetpack Compose application with bilingual navigation and a light mint/cream glassmorphism theme.
- Live Gregorian and Hijri date cards on Home.
- Core domain models for Waqt/Jamaat schedules, calculation options, sound profiles, and automation sessions.
- Offline Adhan prayer-calculation adapter (Karachi/Hanafi defaults; configurable).
- Versioned local SQLite schema for prayer schedules, active sound leases, sound-state snapshots, and automation events.
- Centralized Silent/Vibrate lease policy and Android AudioManager adapter.
- Per-session restore alarms with exact-alarm capability checks and inexact fallback.
- Recovery receiver for reboot and system date/time/timezone changes.
- Unit tests for trigger resolution and overlapping sound-lease policy.

## Important limitations

- The current Compose screens are not yet wired to the new schedule repository.
- Prayer activation alarms are not yet created.
- GPS geofencing, QR scanning, NFC detection, and permission onboarding are not complete.
- Android may require Notification Policy Access to apply Silent mode. Exact alarms may require user-granted special access.
- Physical-device testing and OEM background restrictions still need validation.
- The application does not claim 100% trigger delivery.

## Planned MVP

- Separate Waqt Start and Jamaat Time for each prayer.
- User-configurable trigger basis and offsets.
- Mosque detection through GPS, QR, and NFC.
- Safe overlapping session coordination and restoration.
- Offline-first operation with no mandatory login, ads, or subscription.

## Download the current preview

See [GitHub Releases](https://github.com/Abusaeed-bd/Masjid-Mode/releases) for the latest UI preview APK. The preview APK is not yet a production automation release.

## Documentation

- [SRS](docs/SRS.md)
- [Project Blueprint](docs/PROJECT_BLUEPRINT.md)
- [Technical Specification](docs/TECHNICAL_SPECIFICATION.md)
- [Database Schema](docs/DATABASE_SCHEMA.md)
- [UI/UX Guidelines](docs/UI_UX_GUIDELINES.md)
- [Implementation Status](docs/IMPLEMENTATION_STATUS.md)
- [Build Setup](docs/BUILD_SETUP.md)

## License

Apache License 2.0.
