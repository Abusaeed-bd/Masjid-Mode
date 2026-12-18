# User Flows

## Flow 1 — First launch

1. User opens Masjid Mode.
2. Onboarding explains purpose, privacy, and platform limitations.
3. User chooses language and theme.
4. User selects prayer automation, mosque detection, or both.
5. App requests only permissions needed for the selected feature, with a clear explanation.
6. User reaches Home with an Automation Health checklist.

**Failure path:** Permission denied → feature remains off; show what will not work and a route to Android Settings.

## Flow 2 — Configure prayer automation

1. User opens Prayer settings.
2. Selects location or enters coordinates.
3. Chooses calculation method, Asr method, high-latitude rule, and timezone.
4. App previews Waqt Start values.
5. User enters local Jamaat times (optionally per date or recurring schedule in a later iteration).
6. User selects trigger basis per prayer: Waqt Start or Jamaat Time.
7. User configures lead/offset, duration, and sound profile.
8. User enables prayer automation.
9. App validates missing values and exact-alarm capability, then schedules eligible events.

**Failure path:** Jamaat selected but missing → do not schedule that prayer; show an actionable warning.

## Flow 3 — Add mosque by GPS

1. User selects Add Mosque → GPS.
2. App requests foreground location; explains background location only if needed for background geofencing.
3. User chooses current location or map position, name, and radius.
4. User tests and saves the geofence.
5. App registers the geofence and displays status.

**Failure path:** location unavailable or permission denied → offer QR/NFC/manual alternative.

## Flow 4 — Register QR or NFC

- QR: open scanner, scan a supported app-specific code, confirm mosque details, save.
- NFC: enable NFC on device, scan supported tag, confirm association, save.
- Unsupported or duplicate identifier → explain and allow retry or edit.

## Flow 5 — Activation and restoration

1. Trigger event arrives.
2. Engine validates that automation is enabled and event is current.
3. Create or load idempotent session lease and persist it.
4. Sound State Manager captures baseline if this is the first lease.
5. Apply requested profile and verify actual device state.
6. Show active session notification/status.
7. At expiry or mosque exit, release only the relevant lease.
8. If no leases remain and no user override exists, restore baseline and verify.
9. Record outcome in history.

## Flow 6 — Overlapping sessions

Example: prayer session starts while user is already in a mosque.
- Existing baseline remains unchanged.
- New lease is added.
- When either lease ends, sound remains in the active profile while at least one lease remains.
- Only after all leases end may restoration occur.
- Manual override takes precedence over automatic restoration.

## Flow 7 — Manual user override

1. User changes ringer mode while an automation session is active.
2. App detects or later reconciles the discrepancy.
3. Mark override and avoid forcing the previously captured baseline over the user's choice.
4. Explain that automatic restoration was skipped.
5. User can explicitly resume automation or end all sessions.

## Flow 8 — Reboot / time change

1. Device broadcasts boot, date/time, timezone, or package replacement event.
2. Receiver schedules lightweight reconciliation.
3. Repository reloads current schedules and sessions.
4. Expired sessions are reconciled; eligible future alarms are rebuilt idempotently.
5. Health screen reports any permission or scheduling failure.

## Flow 9 — Troubleshooting

1. User opens Automation Health.
2. App shows issue (exact alarm access, location, NFC, camera, notification, background restriction).
3. User opens the relevant system settings or follows guidance.
4. App rechecks capability and updates status.
