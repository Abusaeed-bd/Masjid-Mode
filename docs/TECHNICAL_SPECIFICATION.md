# Technical Specification

## 1. Architecture

Use Kotlin, Jetpack Compose, MVVM, and Clean Architecture.

- **Presentation:** Compose screens, ViewModels, navigation, UI state.
- **Domain:** use cases, entities, repository interfaces, scheduling/session policies.
- **Data:** local SQLite storage with explicit schema versioning and forward-only migrations.
- **Platform integration:** AlarmManager, AudioManager, NotificationManager, GeofencingClient, NFC, camera/QR scanning, boot/time receivers.

The first core implementation uses a versioned SQLiteOpenHelper-backed local store while repository/domain boundaries are established. It does not use destructive migrations. Room can be introduced later if it materially improves the implementation.

## 2. Proposed module/package layout

```text
app/
  core/{common,datetime,permissions,notification,utils}/
  data/{local,preferences,repository}/
  domain/{model,repository,usecase}/
  feature/{onboarding,home,prayer,mosque,detection,session,history,settings,health}/
  service/{prayer,geofence,qr,nfc,sound,session}/
  receiver/{SessionExpiryReceiver,AutomationRecoveryReceiver,PrayerAlarmReceiver,GeofenceReceiver}/
```

## 3. Prayer scheduling

The initial implementation adapter uses Adhan Kotlin `com.batoulapps.adhan:adhan2:0.0.7` for offline prayer-time calculations. The default Bangladesh-oriented profile is Karachi calculation with Hanafi Asr; users can select an alternative supported method and Standard Asr.

1. Load selected location, timezone, calculation method, Asr method, high-latitude rule, and offsets.
2. Calculate daily Waqt times using the Adhan library.
3. Load local Jamaat overrides separately.
4. Resolve each enabled prayer trigger from its configured basis.
5. Positive trigger offset means minutes before the selected Waqt/Jamaat value; negative means minutes after.
6. Missing Jamaat data never falls back to Waqt.
7. Recalculate after date, timezone, location, calculation setting, or schedule changes.

Prayer calculation cannot infer a mosque's Jamaat time; it must be entered or imported from a trusted user-selected source.

## 4. Alarm strategy

The first prayer activation scheduler now resolves each saved schedule using its explicit Waqt/Jamaat basis, gives each prayer/date a unique PendingIntent identity, and starts a persisted sound lease through the centralized SoundSessionManager. The automation manager prepares today's and tomorrow's daily prayer schedules when calculation settings are available.

- Use AlarmManager for time-sensitive prayer activation and restore deadlines.
- Check exact-alarm capability before relying on exact scheduling.
- Use an inexact allow-while-idle restore alarm when exact-alarm permission is unavailable; report the degraded precision.
- WorkManager is for deferrable maintenance, not minute-precise triggers.
- Use unique PendingIntent identities per session.
- Rebuild active session restore alarms after boot, date/time/timezone changes, and app replacement.

## 5. Sound State Manager

The first implementation includes a centralized SoundSessionManager, persisted sound leases/state snapshots/events, an AudioManager adapter with read-back verification, and per-session restore alarms.

- Capture the original ringer mode on the first active lease.
- Persist each session before changing ringer mode.
- Additional prayer/mosque sessions add leases.
- Silent takes precedence over Vibrate while leases overlap.
- Restore the original state only after every lease is ended and no user override is detected.
- Validate actual state after applying a profile.
- Fixed-volume devices and platform errors are logged as failures.

### User override

Compare current device ringer mode with the last successfully applied mode before reapplying or restoring. A mismatch is treated as a manual override; automatic re-application and restoration are skipped. An explicit user resume action establishes a new baseline.

### Android permission behavior

On modern Android, programmatic transitions that affect Do Not Disturb can require Notification Policy Access. The app must explain this special access and report `NOTIFICATION_POLICY_ACCESS_REQUIRED` rather than claiming that Silent was applied. Exact alarms also require user-granted access on many fresh installs.

## 6. Mosque detection

### GPS
- Use Play Services geofencing with user-configured radius and transitions.
- Request background location only when the user enables a feature that requires it.
- Avoid continuous location polling.
- Handle delayed/duplicate enter and exit events and add an exit grace period.

### QR
- Use camera permission only when scanning.
- Use ML Kit barcode scanning or an equivalent maintained scanner.
- QR payloads use an app-defined identifier format; arbitrary payloads are never executed.

### NFC
- Use Android NFC APIs and associate a tag identifier or app-defined payload with a mosque record.
- Explain device NFC requirements and tag setup.
- Handle unavailable NFC hardware and unreadable tags gracefully.

## 7. Permissions

Request permissions contextually with explanation:
- ACCESS_COARSE_LOCATION / ACCESS_FINE_LOCATION for geofencing.
- ACCESS_BACKGROUND_LOCATION only where required and policy allows.
- NFC for tag reading.
- CAMERA for QR scanning.
- POST_NOTIFICATIONS on Android 13+ where notifications are used.
- SCHEDULE_EXACT_ALARM where exact restore/prayer timing is needed.
- RECEIVE_BOOT_COMPLETED for session/alarm recovery.
- ACCESS_NOTIFICATION_POLICY for Silent transitions that Android blocks without Notification Policy Access.

## 8. Lifecycle and recovery

Rebuild schedules after boot, time/date/timezone changes, app replacement, schedule edits, location/calculation changes, and exact-alarm permission grants. Make rebuilds idempotent.

Persist enough metadata to recover session expirations after process death. Do not rely on in-memory timers.

## 9. Testing

- Unit: trigger selection, offsets, date/timezone, lease overlap, expiry, manual override.
- Integration: SQLite persistence, repository behavior, alarm planning.
- Instrumented: permission flows, AudioManager verification, receiver behavior.
- UI: onboarding, schedule edits, mosque registration, session and health states.
- Device matrix: Android releases and OEM background/battery restrictions.

## 10. Observability

Record structured local events such as scheduled, activated, apply-success, apply-failure, lease-released, restore-success, restore-skipped-user-override, permission-missing, and alarm-rebuild. Avoid storing movement trails.
