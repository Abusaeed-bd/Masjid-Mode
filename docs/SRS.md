# Software Requirements Specification (SRS)

**Product:** Masjid Mode  
**Platform:** Android  
**Status:** Draft for implementation

## 1. Purpose

Specify behavior and quality requirements for an Android app that changes the phone's sound profile during prayer windows and mosque visits, then restores it safely.

## 2. Users and operating assumptions

- Primary user: a person who wants their phone silenced or set to vibrate during salah or while in a mosque.
- Core features must not require account creation or network access after required schedule/location data is available.
- The user grants permissions selectively.
- Android and OEM policies may delay or prevent background execution.

## 3. Functional requirements

### FR-01 Onboarding
The app shall explain prayer automation, mosque detection, required permissions, and Android limitations before requesting access.

### FR-02 Prayer schedule
The app shall support Fajr, Dhuhr, Asr, Maghrib, and Isha. Each prayer record shall support Waqt Start and optional Jamaat Time separately.

### FR-03 Calculation preferences
The app shall allow configuration of calculation method, location, timezone, Asr method (Standard/Hanafi), high-latitude rule, and per-prayer minute offsets. The chosen calculation library and version must be documented in the implementation.

### FR-04 Schedule source
The app shall support automatic Waqt calculation and manual schedule entry. A local manual override shall allow Jamaat times to be entered independently of calculated Waqt values.

### FR-05 Trigger basis
For each prayer, the user shall select Waqt Start or Jamaat Time as the trigger basis and configure an offset in minutes. Missing Jamaat data shall not silently fall back to an unintended time; the app shall explain that the trigger is not configured.

### FR-06 Duration
The user shall configure the sound-profile duration for each prayer. The app shall display the next activation and active session end time.

### FR-07 Mosque management
The user shall add, edit, enable, disable, and remove mosque profiles with optional name, coordinates, geofence radius, QR identity, and NFC tag identity.

### FR-08 Mosque detection
The app shall support user-enabled GPS geofence, QR scan, and NFC tag detection. Duplicate events from multiple sensors shall be deduplicated into a single logical session where appropriate.

### FR-09 Sound profiles
MVP profiles shall include Silent and Vibrate. DND may be added only with explicit user enablement and Notification Policy Access handling.

### FR-10 Session management
Every automation activation shall create a persisted session/lease with source, start, expiry, and state. Overlapping sessions shall be coordinated centrally.

### FR-11 Safe restoration
The app shall restore the original sound state only after all active leases have ended and no manual override is detected. Restoration shall be validated by reading the resulting device state.

### FR-12 Manual controls
The user shall be able to pause automation, end an active session, or manually select a sound state from the app. Manual user changes must not be silently undone.

### FR-13 Health and history
The app shall show permissions, exact-alarm capability, automation engine status, recent events, failures, and restore outcomes.

### FR-14 Lifecycle recovery
The app shall rebuild eligible scheduled triggers after reboot, date change, time change, timezone change, app update, schedule edit, or relevant permission grant.

### FR-15 Localization and accessibility
The app shall support English and Bengali, scalable text, semantic labels, sufficient contrast, and accessible touch targets.

## 4. Non-functional requirements

- **NFR-01 Privacy:** MVP data remains local; no account or cloud service is required.
- **NFR-02 Reliability:** failures must be logged and surfaced; do not promise 100% trigger delivery.
- **NFR-03 Performance:** common screens should load from local storage without network dependency.
- **NFR-04 Battery:** use geofences and scheduled alarms rather than continuous location polling.
- **NFR-05 Security:** use platform permission controls; do not store secrets in source control.
- **NFR-06 Maintainability:** Clean Architecture boundaries and automated tests for domain logic.
- **NFR-07 Compatibility:** support the selected min SDK and test behavior across supported Android releases and OEM variants.
- **NFR-08 Data integrity:** persist sessions before applying device state changes and make operations idempotent.

## 5. Key use cases

1. Configure prayer calculation and choose trigger basis for each prayer.
2. Enter local Jamaat times for a mosque.
3. Enable prayer automation.
4. Add a mosque geofence / QR / NFC identifier.
5. Enter a mosque and activate silent mode.
6. Leave or expire a mosque session and restore sound safely.
7. Handle simultaneous prayer and mosque sessions.
8. Reboot device and reconstruct future alarms.
9. Detect manual ringer change and respect it.
10. Diagnose missing permissions or automation failure.

## 6. Acceptance criteria

- A prayer can have different Waqt and Jamaat values.
- A prayer's configured trigger basis determines the scheduled activation.
- A missing required schedule value produces a visible configuration warning.
- Concurrent leases do not cause premature restoration.
- Ending one lease leaves the device muted while another active lease remains.
- Manual override is not overwritten by a later automatic restore.
- Permission denial leaves the feature disabled with clear instructions.
- App reports actual applied sound state, not just the requested state.

## 7. Out of scope for MVP

- Cloud account and cross-device sync.
- Public mosque directory.
- Social features.
- Guaranteed operation while device is powered off, forcibly stopped, or restricted by OEM policy.
