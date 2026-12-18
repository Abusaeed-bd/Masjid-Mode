# UI/UX Guidelines

## 1. Design direction

Modern, minimal, calm, Islamic-inspired without relying on ornamental decoration. The interface should feel respectful and reassuring rather than alarm-like.

**Tagline:** Your Phone, Silent. Your Prayer, Undisturbed.

## 2. Principles

- Prioritize the next useful action and current automation state.
- Show Waqt and Jamaat as distinct concepts.
- Use clear plain-language explanations for permissions.
- Keep controls reversible and visible.
- Show actual device state and automation health.
- Avoid implying that an alarm or location trigger is guaranteed.
- Support Bengali and English, light and dark themes, large text, and screen readers.

## 3. Navigation

Bottom navigation:
1. Home
2. Prayer
3. Mosques
4. History
5. Settings

Help and Automation Health are accessible from Home and Settings.

## 4. Screen inventory

### 4.1 Splash / onboarding
Brand mark, concise value statement, privacy summary, Continue.

### 4.2 Permission setup
One permission per step, why it is required, what feature depends on it, Not now / Continue, and a status indicator. Do not request all permissions on launch.

### 4.3 Home dashboard
- Next prayer and Waqt time.
- Jamaat time when configured.
- Next scheduled activation and selected basis.
- Prayer automation status.
- Mosque detection status.
- Current sound profile and active session countdown.
- Automation health warnings.
- Prominent pause/resume and manual restore controls.

### 4.4 Prayer times
Daily five-prayer list; Waqt and Jamaat values separately; automatic/manual source indicator; edit action; date navigation.

### 4.5 Manual schedule
Date, prayer, Waqt Start, Jamaat Time, trigger basis, offset, duration, sound profile, Save.

### 4.6 Automatic calculation settings
Location, timezone, calculation method, Asr method (Standard/Hanafi), high-latitude rule, per-prayer offsets, preview.

### 4.7 Per-prayer settings
Enabled state, trigger basis, missing Jamaat warning, offset, duration, sound profile.

### 4.8 Mosque list and add mosque
List enabled/disabled mosques; add by map/location, QR registration, or NFC tag; configurable radius; test detection.

### 4.9 Mosque details
Name/address, detection methods enabled, radius, linked tag identifiers, session behavior, edit/delete.

### 4.10 QR scanner
Camera preview, scan guidance, privacy hint, manual fallback.

### 4.11 NFC setup
Explain tag placement and registration; scan result and test status.

### 4.12 Active session
Source (prayer/mosque), name, profile, remaining time, other active leases, End this session, Pause automation.

### 4.13 History
Filter by date and event outcome; show activation and restoration records, not a movement timeline.

### 4.14 Settings
Language, theme, default profile, automation toggles, notification settings, privacy/data controls, about/license.

### 4.15 Help / Automation Health
Permission states, exact alarm availability, location status, last alarm rebuild, recent errors, OEM battery guidance, troubleshooting.

## 5. Reusable components

- PrayerTimeRow: prayer name, Waqt, Jamaat, source badge.
- AutomationStatusCard: enabled/paused/needs attention.
- SoundProfileSelector: Silent / Vibrate.
- DurationPicker: minutes or preset.
- PermissionStatusRow: status, feature dependency, action.
- SessionCountdownCard: source and remaining time.
- HealthWarningBanner: actionable warning and explanation.
- MosqueMethodChip: GPS / QR / NFC.

## 6. Visual system (initial proposal)

- Use a restrained deep-green primary, warm neutral surfaces, and a small accent color for selected actions.
- Reserve warning colors for genuine permission or automation issues.
- Rounded cards with modest elevation; avoid excessive gradients and ornament.
- Use consistent 8dp spacing scale.
- Minimum 48dp touch targets.
- Typography: platform-readable sans-serif; support Bengali fallback fonts and dynamic type.
- Use semantic icons with text labels; color must not be the only status indicator.

Exact color tokens and typography styles will be finalized in the design-system source before UI implementation.

## 7. UI states to design

Every screen must cover loading, empty, success, error, permission denied, disabled, and offline states where relevant. Session UI must distinguish scheduled, active, exit pending, completed, failed, and user override.


## 8. Implemented prototype behavior

The current Compose prototype includes five primary tabs and two secondary pages (Active Session and Automation Health). The language switch updates key labels between English and Bengali; the appearance switch updates the Material 3 theme immediately.

The Prayer screen includes an in-memory editor for Waqt Start, Jamaat Time, trigger basis, and duration. The Mosques screen includes an in-memory add/remove form and detection-method selection. These controls are UI demonstrations only; they are not connected to Room, prayer calculation, Android alarms, GPS, Camera, NFC, or AudioManager.

Refer to [UI_SCREEN_SPEC.md](UI_SCREEN_SPEC.md) for screen behavior and acceptance criteria.
