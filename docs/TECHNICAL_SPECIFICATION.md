# Technical Specification

## 1. Architecture

Use Kotlin, Jetpack Compose, MVVM, and Clean Architecture.

- **Presentation:** Compose screens, ViewModels, navigation, UI state.
- **Domain:** use cases, entities, repository interfaces, scheduling/session policies.
- **Data:** Room DAOs/entities, DataStore preferences, repository implementations.
- **Platform integration:** AlarmManager, AudioManager, NotificationManager, GeofencingClient, NFC, camera/QR scanning, boot/time receivers.

Dependency injection: Hilt. Asynchronous work: Kotlin coroutines and Flow.

## 2. Proposed module/package layout

```text
app/
  core/
    common/
    datetime/
    permissions/
    notification/
    utils/
  data/
    local/{dao,database,entities,converters}/
    preferences/
    repository/
  domain/
    model/
    repository/
    usecase/
  feature/
    onboarding/
    home/
    prayer/
    mosque/
    detection/
    session/
    history/
    settings/
    health/
  service/
    prayer/
    geofence/
    qr/
    nfc/
    sound/
    session/
  receiver/
    PrayerAlarmReceiver
    RestoreAlarmReceiver
    BootReceiver
    TimeChangeReceiver
    GeofenceReceiver
  di/
```

## 3. Prayer scheduling

1. Load selected location, timezone, calculation method, Asr method, high-latitude rule, and offsets.
2. Calculate daily Waqt times using a maintained prayer-time library; validate against known test vectors.
3. Load local Jamaat overrides separately.
4. Resolve each enabled prayer's trigger time from configured basis.
5. Apply signed offset consistently: positive values move activation earlier; negative values move it later. The prayer editor exposes this as a five-minute-step control from 120 minutes early to 120 minutes late.
6. Schedule unique alarms for prayer/date.
7. Recalculate after date, timezone, location, calculation setting, or schedule changes.

Prayer calculation cannot infer a mosque's Jamaat time. It must be entered or imported from a trusted user-selected source; MVP uses manual entry.

## 4. Alarm strategy

- Use AlarmManager for time-sensitive prayer activation and restore deadlines.
- Check exact-alarm capability before relying on exact scheduling. Prefer `SCHEDULE_EXACT_ALARM` where appropriate; evaluate current Play policy before considering `USE_EXACT_ALARM`.
- WorkManager is for deferrable maintenance, not minute-precise prayer triggers.
- Use unique PendingIntent identities incorporating event type, prayer, date, and session identifier.
- Persist pending schedule/session metadata before scheduling the platform alarm.
- Rebuild alarms on boot, date/time/timezone change, app replacement, schedule changes, and exact-alarm access changes.
- Gracefully degrade and surface status when exact alarms are unavailable.

## 5. Sound State Manager

The Sound State Manager is the only component allowed to apply automatic sound-profile changes.

### Lease/session model
- On first active lease, capture original ringer mode and relevant state.
- Persist a session before applying the requested state.
- Additional prayer/mosque sessions add leases; they do not overwrite the original baseline.
- On lease expiry, release only that lease.
- Restore original state only when there are no active leases and no user override.
- Verify actual state after applying AudioManager changes.
- Record errors and expose them to the health screen.

### User override
Observe device ringer state where feasible and compare with the app's last applied state. If a user changes the ringer mode during automation, mark override and do not force restoration to the older baseline. Provide an explicit in-app resume/reset path.

### Profiles
- Silent: `AudioManager.RINGER_MODE_SILENT`.
- Vibrate: `AudioManager.RINGER_MODE_VIBRATE`.
- Silent transitions: on Android versions that gate ringer changes affecting Do Not Disturb, check NotificationManager.isNotificationPolicyAccessGranted() before changing into or out of Silent. Request the special access through Android settings and verify it after return. This access is distinct from implementing DND schedules.
- DND scheduling: optional advanced feature; it is not part of the MVP.

## 6. Mosque detection

### GPS
- Use Play Services geofencing with user-configured radius and transitions.
- Request background location only when the user enables a feature that truly needs it, with clear rationale.
- Avoid continuous location polling.
- Handle delayed/duplicate enter and exit events.
- Add debounce/exit grace periods to reduce GPS boundary jitter.

### QR
- Use camera permission only when scanning.
- Use ML Kit barcode scanning or an equivalent maintained scanner.
- QR payload should contain an app-defined opaque mosque identifier or signed/validated format; do not trust arbitrary payloads as executable instructions.

### NFC
- Use Android NFC APIs and associate a tag identifier or app-defined payload with a mosque record.
- Explain device NFC requirements and tag setup to the user.
- Handle unavailable NFC hardware and unreadable tags gracefully.

## 7. Permissions

Request permissions contextually with explanation. Candidate permissions include:
- ACCESS_COARSE_LOCATION / ACCESS_FINE_LOCATION for geofencing.
- ACCESS_BACKGROUND_LOCATION only where background geofence behavior requires it and policy allows.
- NFC for tag reading.
- CAMERA for QR scanning.
- POST_NOTIFICATIONS on Android 13+ for visible session/health notifications where applicable.
- SCHEDULE_EXACT_ALARM when exact alarm access is needed and permitted.
- ACCESS_NOTIFICATION_POLICY when Silent ringer transitions require Notification Policy Access.
- RECEIVE_BOOT_COMPLETED for rebuilding schedules.
- Notification Policy Access must be clearly explained as a ringer-control requirement; it does not mean the app implements DND scheduling.

Permission names, platform version behavior, and Google Play policy must be revalidated during implementation and release.

## 8. Lifecycle and recovery

Rebuild schedules after BOOT_COMPLETED, TIME_SET, TIMEZONE_CHANGED, DATE_CHANGED, MY_PACKAGE_REPLACED, schedule edit, location/calculation change, and exact-alarm access grant. Make rebuild idempotent.

Persist enough metadata to recover session expirations after process death. Do not assume an in-memory timer survives.

## 9. Testing

- Unit: trigger selection, offsets, date/timezone changes, lease overlap, expiry, manual override.
- Integration: Room persistence, repository behavior, alarm planning.
- Instrumented: permission flows, AudioManager state checks, receiver behavior.
- UI: onboarding, schedule edit, mosque registration, session and health states.
- Device matrix: Android versions and OEM battery/background restrictions.

## 10. Observability

Record structured local events such as scheduled, activated, apply-success, apply-failure, lease-released, restore-success, restore-skipped-user-override, permission-missing, and alarm-rebuild. Avoid storing precise movement history unless essential and explicitly disclosed.
