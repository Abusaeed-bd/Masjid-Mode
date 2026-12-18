# Database Schema

Room is the proposed structured local store. Names and types are an implementation starting point; migrations and constraints must be added with the first schema version.

## 1. Entities

### Mosque
- id: String (UUID, primary key)
- name: String
- address: String?
- latitude: Double?
- longitude: Double?
- geofenceRadiusMeters: Float?
- qrCodeId: String?
- nfcTagId: String?
- isEnabled: Boolean
- createdAt: Instant

### PrayerLocation
- id: String (UUID, primary key)
- name: String
- latitude: Double?
- longitude: Double?
- timezoneId: String
- scheduleSource: ScheduleSource
- calculationMethodId: String?
- asrMethod: AsrMethod
- highLatitudeRule: String?
- isDefault: Boolean

### PrayerSchedule
- id: String (UUID, primary key)
- locationId: String (foreign key)
- prayerName: PrayerName
- scheduleDate: LocalDate
- waqtStart: Instant?
- jamaatTime: Instant?
- sourceType: ScheduleSource
- isEnabled: Boolean
- triggerBasis: TriggerBasis
- offsetMinutes: Int
- silentDurationMinutes: Int
- soundProfile: SoundProfile

### AutomationSession
- id: String (UUID, primary key)
- prayerScheduleId: String? (foreign key)
- mosqueId: String? (foreign key)
- sourceType: SessionSource
- sessionKey: String (unique idempotency key)
- scheduledAt: Instant?
- activatedAt: Instant?
- expiresAt: Instant
- status: SessionStatus
- soundProfile: SoundProfile

### SoundStateSnapshot
- id: Int (singleton primary key)
- originalRingerMode: Int
- lastAppliedRingerMode: Int?
- isUserOverride: Boolean
- isActive: Boolean
- updatedAt: Instant

### AutomationEvent
- id: String (UUID, primary key)
- sessionId: String?
- eventType: String
- sourceType: SessionSource?
- eventTimestamp: Instant
- result: String
- errorCode: String?

### AppSettings
- id: Int (singleton primary key)
- language: String
- theme: String
- autoRestore: Boolean
- defaultSoundProfile: SoundProfile
- reminderEnabled: Boolean
- reminderMinutes: Int
- exactAlarmCapabilityLastCheckedAt: Instant?

## 2. Enums

- PrayerName: FAJR, DHUHR, ASR, MAGHRIB, ISHA
- ScheduleSource: MANUAL, AUTOMATIC
- TriggerBasis: WAQT_START, JAMAAT_TIME
- SoundProfile: SILENT, VIBRATE (DND optional)
- AsrMethod: STANDARD, HANAFI
- SessionSource: PRAYER, MOSQUE_GPS, MOSQUE_QR, MOSQUE_NFC
- SessionStatus: PENDING, ACTIVE, EXIT_PENDING, COMPLETED, CANCELLED, FAILED

## 3. Relationships and constraints

- PrayerLocation 1-to-many PrayerSchedule.
- PrayerSchedule 1-to-many AutomationSession over time.
- Mosque 1-to-many AutomationSession.
- AutomationSession may reference either a prayer schedule or mosque, not both; enforce with a check/validation rule.
- Unique sessionKey prevents duplicate activation.
- Store prayer local date and timezone context so midnight/timezone changes can be reconciled.
- Do not store raw QR images or continuous location trails.
- Add indexes for scheduleDate, status, expiresAt, mosqueId, and sessionKey.

## 4. DataStore preferences

Use DataStore for lightweight settings such as onboarding completion, selected language/theme, automation enablement toggles, and last selected location id. Avoid duplicating relational schedule data in preferences.

## 5. Migration and integrity

- Use explicit Room migrations; do not use destructive migration in production.
- Persist session state before changing device ringer mode.
- Use database transactions for lease transitions.
- Make alarm rebuild and session cleanup idempotent.
