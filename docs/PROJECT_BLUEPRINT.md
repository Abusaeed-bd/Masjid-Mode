# Masjid Mode — Project Blueprint

## 1. Product vision

Masjid Mode helps reduce phone interruptions around salah by automatically applying a user-selected sound profile during prayer windows and mosque visits, then restoring the prior state safely.

**Tagline:** Your Phone, Silent. Your Prayer, Undisturbed.

## 2. Problem

Phones can ring or vibrate during salah or inside a mosque. Manual silencing is easy to forget and manual restoration is also often forgotten. Automation can help, but Android background execution, permissions, and device-specific behavior make reliability a central design challenge.

## 3. Product principles

1. Prayer-respectful, unobtrusive UX.
2. Predictable and reversible automation.
3. Privacy-first, offline-first operation.
4. User control over schedules, triggers, duration, and sound profile.
5. Honest health reporting instead of unrealistic reliability promises.
6. Accessible Bengali and English interfaces.

## 4. MVP scope

### Included
- Prayer schedules for Fajr, Dhuhr, Asr, Maghrib, and Isha.
- Automatic Waqt start calculation using selected location and calculation preferences.
- Manual schedule and per-mosque Jamaat times.
- Trigger basis selection: Waqt Start or Jamaat Time; configurable offset.
- GPS geofence, QR, and NFC mosque detection.
- Silent and Vibrate profiles.
- Duration-based restoration and overlapping session coordination.
- Automation health, permissions guidance, event history, manual pause/restore.
- Light/dark theme and Bengali/English localization.

### Deferred / optional
- Cloud backup and sync.
- User accounts.
- Shared mosque directory and community-submitted timetables.
- Subscription or advertising (not planned for MVP).
- Advanced DND profile, pending policy/access review.
- Wearable integrations and cross-platform support.

## 5. Main subsystems

- **Prayer Schedule Engine:** calculates Waqt times and merges local manual overrides for Jamaat.
- **Prayer Automation Engine:** schedules time-triggered sessions.
- **Mosque Detection Engine:** observes enabled geofence, QR, and NFC triggers.
- **Sound State Manager:** owns state transitions, overlapping sessions, user override detection, and restoration.
- **Permission & Health Monitor:** surfaces missing access, exact-alarm status, background restrictions, and recent failures.
- **Local Data Layer:** Room for structured records; DataStore for preferences.

## 6. Delivery phases

1. Product foundations: documentation, requirements, design system, screen flows.
2. Android shell: Gradle project, Compose theme, navigation, onboarding.
3. Prayer feature: location, calculation settings, manual schedule and Jamaat overrides.
4. Sound/session core: safe state manager, duration leases, restore scheduling.
5. Mosque detection: GPS, QR and NFC with deduplication.
6. Hardening: reboot/time-change rescheduling, permissions, OEM testing, accessibility, privacy.
7. Release: signed builds, store listing, privacy policy, beta feedback, Play Console compliance.

## 7. Success criteria

- Users can understand and configure the next prayer trigger without specialist knowledge.
- Manual changes are respected and automation can be paused quickly.
- Overlapping sessions do not restore sound prematurely.
- Automation failures and missing permissions are visible.
- Core schedules and mosque configuration are usable offline.
- No location or prayer-visit data leaves the device in the MVP.

## 8. Key risks

- Exact alarm access and Android version differences.
- OEM background execution and battery restrictions.
- GPS geofence latency and boundary uncertainty.
- NFC/QR availability and accidental duplicate triggers.
- Conflicts between simultaneous mosque and prayer sessions.
- Device policy restrictions on changing ringer mode.
- Incorrect or stale user-entered Jamaat time.

Mitigation: explicit setup checks, conservative session design, event logging, manual controls, tests, and clear limitations.
