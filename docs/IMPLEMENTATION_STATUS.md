# Implementation Status

## Milestone 1 — Core prayer and sound-session foundation

### Implemented on the feature branch
- Domain models for prayers, calculation preferences, Waqt/Jamaat trigger basis, sound profiles, and sessions.
- Offline Adhan Kotlin prayer-time calculator adapter.
- Bangladesh-oriented default profile: Karachi calculation method and Hanafi Asr; alternate methods and Standard Asr are supported by the domain settings.
- Explicit trigger resolution: a Jamaat trigger never silently falls back to Waqt; positive offsets mean earlier activation.
- Versioned SQLite storage for prayer schedules, active sound leases, sound-state snapshots, and automation events.
- Local prayer-schedule repository.
- Centralized Sound Session Manager and Android AudioManager adapter.
- Overlapping lease policy: Silent takes precedence over Vibrate.
- Restore only after the last lease, unless a user override is detected.
- Per-session restore alarms with exact-alarm capability check and inexact fallback.
- Offline local calculation settings storage (coordinates, timezone, method, Asr method).
- Prayer activation alarm planner for today's and tomorrow's generated prayer schedules.
- Prayer activation receiver that validates the saved schedule before requesting a sound session.
- Recovery receiver for reboot and date/time/timezone/app replacement changes.
- Unit tests for trigger choice, missing Jamaat, offset semantics, lease precedence, and restore policy.

### Not yet implemented
- Compose screens wired to persistent schedules and calculation settings.
- Permission onboarding for exact alarms and Notification Policy Access.
- GPS geofences, exit debounce, QR scanning, and NFC setup.
- Full activity-history UI and physical-device/OEM test matrix.

### Safety notes
- The Sound Session Manager is the only component intended to apply automatic sound changes.
- Android may require Notification Policy Access for a programmatic Silent transition; the controller reports a clear error if access is missing.
- Exact restore alarms are used only when Android grants exact-alarm access; otherwise an inexact fallback is scheduled.
- AudioManager changes are read back and verified. Fixed-volume policies and service errors are not treated as success.
- A detected manual ringer-mode change prevents automatic re-application and restoration of the older baseline.
- Physical-device and OEM testing is still required before production use.


## QR detection milestone

- Google Code Scanner 16.1.0 is used for user-initiated foreground QR scanning. It delegates camera handling to Google Play services and does not require the app to request CAMERA permission.
- A QR payload is stored locally as an opaque mosque identifier; arbitrary QR text is never executed or opened.
- Register a QR against a saved mosque, then scan it on arrival to start a time-limited Silent session.
- This is a foreground scan flow, not continuous background camera scanning.
