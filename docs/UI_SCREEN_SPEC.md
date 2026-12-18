# UI Screen Specification

## UI milestone: Interactive Compose prototype

This milestone replaces the initial placeholder screens with a connected, bilingual Jetpack Compose prototype. It is a presentation and interaction layer only; it does not yet trigger Android sound changes, request sensitive permissions, calculate prayer times, or register geofences.

## Navigation model

Primary bottom navigation:
- Home
- Prayer
- Mosques
- Activity
- Settings

Secondary pages use the top-bar back action:
- Active Session
- Automation Health

## Screen behavior

### Home
- Welcome header and product promise.
- Main call to action opens Prayer.
- Summary cards for Prayer Mode and Mosque Mode.
- Quick access to mosque management and Active Session.
- Automation Health shortcut.
- Persistent prototype notice explains that no sound setting is modified.

### Prayer
- Five prayer cards: Fajr, Dhuhr, Asr, Maghrib, Isha.
- Separate Waqt Start and Jamaat Time fields.
- Per-prayer edit dialog with trigger basis (Waqt or Jamaat) and duration choices.
- Schedule edits update in-memory UI state only.
- Location and automatic calculation are shown as not configured / coming soon.

### Mosques
- GPS, QR, and NFC method overview.
- Add Mosque dialog with name, area/address, and preferred detection method.
- Added entries are visible in the list and can be removed.
- Entries are in-memory preview data; no GPS, camera, or NFC API is invoked.

### Active Session
- Shows the empty session state and planned Prayer/Mosque sources.
- No mute, vibrate, or restore action is exposed until the Sound State Manager is implemented.

### Activity
- Empty-state timeline design for future activation and restoration events.
- No location or sound activity is collected in this milestone.

### Settings
- English / বাংলা language selection.
- Light / Dark appearance toggle.
- Privacy-first explanation and Automation Health link.
- Device automation controls remain unavailable until implemented.

### Automation Health
- Lists future checks for prayer schedule, background location, alarms/notifications, and sound control.
- States are explanatory preview states, not live Android permission readings.

## Interaction and state

Prototype state is held in Compose state at the app root where navigation must preserve it:
- Selected page
- Language
- Theme
- Prayer schedule form values
- Mosque entries

The prototype state is intentionally not persisted across process restarts. Room and DataStore integration will be part of the data-layer milestone.

## Design system

- Primary: deep evergreen.
- Secondary accent: muted brass/gold.
- Light surfaces: warm off-white and clean white.
- Dark surfaces: deep green-charcoal.
- Cards: rounded corners, subtle elevation, restrained borders.
- Spacing: consistent 8dp rhythm.
- Typography: Material 3 type scale with platform font fallback for Bengali.
- Accessibility: labelled navigation icons, text-backed status indicators, and large touch targets.

## Completion criteria

- All primary navigation destinations open.
- Secondary pages can return to Home.
- Waqt/Jamaat values and trigger basis can be edited.
- Mosques can be added and removed within the preview session.
- Language and theme changes update the app immediately.
- Every non-functional feature is labelled honestly as preview, not configured, or coming soon.
