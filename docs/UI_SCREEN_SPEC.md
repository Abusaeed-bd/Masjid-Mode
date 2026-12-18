# UI Screen Specification

## UI milestone: Glassmorphism Compose preview

This milestone provides a bilingual Jetpack Compose UI prototype with a light mint/cream glassmorphism theme. It does not trigger Android sound changes, request sensitive permissions, calculate prayer times, or register geofences.

## Navigation

Primary bottom navigation: Home, Prayer, Mosques, Activity, Settings.
Secondary pages: Active Session and Automation Health.

## Home

- Welcome header and product promise.
- Dual Date Bar: Gregorian date and English weekday alongside Hijri date and English weekday.
- The date bar uses the device's current local date and refreshes while the app remains open.
- Gregorian date is formatted in English; Hijri date is formatted in Arabic using the platform Hijrah calendar data.
- Main call to action opens Prayer.
- Summary cards for Prayer Mode and Mosque Mode.
- Quick access to mosque management and Active Session.
- Automation Health shortcut and a persistent preview notice.

## Prayer

- Five prayer cards: Fajr, Dhuhr, Asr, Maghrib, Isha.
- Separate Waqt Start and Jamaat Time fields.
- Per-prayer editor with trigger basis (Waqt or Jamaat) and duration choices.
- Schedule edits update in-memory UI state only.
- Location and automatic calculation are not configured.

## Mosques

- GPS, QR, and NFC method overview.
- Add Mosque form with name, area/address, and preferred detection method.
- Added entries can be removed during the current app session.
- No GPS, camera, or NFC API is invoked.

## Active Session

Shows an empty session state and planned Prayer/Mosque sources. No mute, vibrate, or restore action is exposed until the Sound State Manager is implemented.

## Activity

Empty-state timeline design for future activation and restoration events. No location or sound activity is collected.

## Settings

English / Bengali language selection, Light / Dark appearance toggle, privacy-first explanation, and Automation Health link.

## Automation Health

Lists future checks for prayer schedule, background location, alarms/notifications, and sound control. These are explanatory preview states, not live Android permission readings.

## Design system

- Primary: soft emerald green (#187A57).
- Background: pale mint-cream (#F1F8F3).
- Translucent white glass cards with restrained borders and elevation.
- Highlight containers: pale mint (#DDF3E6).
- Forest-green text for readable contrast.
- 8dp spacing rhythm and Material 3 type scale.

## Completion criteria

- All primary destinations open and secondary pages return to Home.
- Waqt/Jamaat values and trigger basis can be edited.
- Mosques can be added and removed within the preview session.
- Language and theme changes update immediately.
- Home shows live Gregorian and Hijri dates with their respective weekdays.
- Every non-functional feature is clearly labelled as a preview or not configured.
