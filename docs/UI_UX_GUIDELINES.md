# UI/UX Guidelines

## Design direction

Modern, minimal, calm, Islamic-inspired without relying on ornamental decoration.

**Tagline:** Your Phone, Silent. Your Prayer, Undisturbed.

## Principles

- Prioritize the next useful action and current automation state.
- Show Waqt and Jamaat as distinct concepts.
- Use clear plain-language explanations for permissions.
- Keep controls reversible and visible.
- Support Bengali and English, light and dark themes, large text, and screen readers.

## Navigation

Bottom navigation: Home, Prayer, Mosques, History, Settings. Help and Automation Health are accessible from Home and Settings.

## Home dashboard

- Welcome header and product promise.
- Dual Date Bar with Gregorian date + English weekday and Hijri date + Arabic weekday.
- Next prayer and Waqt time; Jamaat time when configured.
- Prayer automation and mosque detection status.
- Current sound profile, active session countdown, and automation health warnings.
- Pause/resume and manual restore controls when implemented.

The Gregorian date uses the device's local date. The Hijri display uses Android's HijrahDate calendar data; local moon-sighting announcements can differ by one day, so the displayed date is indicative rather than a religious authority.

## Other screens

- Prayer times: five-prayer list with Waqt and Jamaat values separately.
- Manual schedule: prayer, Waqt Start, Jamaat Time, trigger basis, offset, duration, sound profile.
- Mosque list: GPS, QR, and NFC registration and radius controls.
- Active session: source, sound profile, remaining time, and safe restore status.
- History: activation and restoration records, not a movement timeline.
- Settings: language, theme, automation, notification, privacy, and data controls.
- Automation Health: permission states, exact alarm availability, location status, and troubleshooting.

## Visual system

- Primary: soft emerald green (#187A57).
- Background: pale mint-cream (#F1F8F3), avoiding a full-screen deep-green treatment.
- Cards: translucent white glass surfaces with subtle borders and soft elevation.
- Highlight containers: pale mint (#DDF3E6).
- Text: deep forest green (#153D2D) with muted green-gray secondary labels.
- Accent: muted brass/gold, used sparingly.
- Keep text contrast high and touch targets at least 48dp.
- Use consistent 8dp spacing and Material 3 typography with Bengali font fallback.

## Prototype boundaries

The current Compose UI is a presentation and interaction prototype. Prayer schedules and mosque entries are in-memory demonstrations only; they are not connected to Room, prayer calculation, Android alarms, GPS, Camera, NFC, or AudioManager. The app does not change the device sound profile in this build.
