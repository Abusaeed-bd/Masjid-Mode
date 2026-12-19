# Changelog

All notable changes to Masjid Mode will be documented here.

## [Unreleased] — Development branch

### Added
- Bilingual Compose app with Home, Prayer, Mosques, Activity, Settings, Active Session and Automation Health screens.
- Local Room persistence for mosque records, prayer schedules, automation sessions and event history.
- DataStore preferences for language, theme, calculation settings, location, sound profile and automation options.
- Adhan prayer-time calculation with calculation-method and Hanafi/Standard Asr options.
- Separate Waqt Start and manually entered Jamaat Time, trigger basis and configurable session duration.
- Exact-alarm prayer triggers, timed restoration alarms and reboot/time-change schedule recovery.
- Sound State Manager with overlapping session leases and user-override protection.
- Live active-session list, manual 30-minute quiet session, session cancellation and local activity history.
- GPS geofence entry/exit handling, mosque-specific QR generation/scanning, and foreground NFC tag registration/reading.
- Live automation-health checks for location, exact alarms, background location, NFC and active sessions.
- GitHub Actions unit-test/build workflow with debug APK artifact upload.

### Changed
- README and build guide now distinguish development-branch implementation from released builds.

### Validation status
- The base Android app build has passed CI previously.
- The latest mosque-detection and QR integration changes are still undergoing CI verification.
- Physical-device testing across Android versions and OEMs is outstanding.
- This development branch is not a production or Play Store release.

## Earlier UI foundation

- Initial Android Gradle project and Compose app shell.
- Home, Prayer, Mosques, History and Settings screens.
- Green-and-neutral light/dark theme and bilingual interface.
- Product blueprint, SRS, technical specification, database schema, UI/UX guidelines and user flows.
- Apache License 2.0 and contribution guidelines.
