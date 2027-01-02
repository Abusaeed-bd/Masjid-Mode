# Changelog

All notable changes to Masjid Mode will be documented here.

## 0.9.1

### Added
- The location is compared with the saved mosques before each prayer, as Android geofences are often late or lost.
  The Mosque page shows what GPS last saw, and warns when the permission or Location is missing.
- A mosque's location can be saved again. The quiet time of each prayer changes in steps of 5 minutes and is listed.

### Changed
- With the automation on, a mosque visit ends at the prayer's own end instead of 45 minutes after Jamaat.

### Fixed
- The sound now returns when the user made the phone quieter during a prayer, unless Do Not Disturb is on.
- History says what the sound had been changed to.

## 0.9.0

### Added
- Jamaat times can be shared as a link or QR code. The receiver compares them with their own before using them.
  The times travel inside the link; the page in `docs/t/` (GitHub Pages) only shows them and opens the app.

### Fixed
- Mosque detection no longer silences the phone again after a prayer's own quiet time has ended.
- History no longer claims that the user turned the sound on; the app only knows that it was on.

## 0.8.0

### Added
- A silent notification to prepare for prayer, 15 minutes before Jamaat or when the Waqt begins. It follows every
  change of the Jamaat time, including the Ramadan times, and can be turned off per prayer.
- Home screen widget with the next Jamaat, a running countdown and the five prayer times.
- Qibla compass.

## 0.7.1

### Fixed
- Looking for an update failed on shared addresses such as a VPN, where GitHub's API limit is used up quickly.
  The app now reads a plain file from the newest release, and says when GitHub, not the internet, is the problem.
- The ornament at the top of each page was cut below the status bar.

## 0.7.0-dev

### Added
- Updates inside the app: it looks for a newer build on GitHub Releases once a day, or when asked, checks the
  file and hands it to Android to install.

## 0.6.0-dev

### Changed
- New light theme: deep green above and below with white cards between, a countdown ring on Home, a floating
  navigation bar and a new two-colour icon family.
- The welcome scene shows for a moment when the app opens; a tap skips it.

### Added
- Save and restore a backup file with prayer times, settings and mosques.
- A setup step that keeps battery saving from stopping the app.
- When an alarm never arrives, the phone goes quiet late if there is still time; otherwise a notification and
  History say which prayer was missed.
- Support for a permanent signing key kept in GitHub Secrets (docs/SIGNING.md).

### Fixed
- History said the sound was restored while another session still kept the phone quiet.

## 0.5.1-dev

### Changed
- Hijri days in the calendar use English digits.

## 0.5.0-dev

### Added
- Ramadan page: Sehri and Iftar countdown and timetable, separate Jamaat times that end with the month,
  Tarawih mode, a Sehri alarm in the phone's clock app, a khatam counter, and moon sighting corrections.
- Calendar with English, Hijri and Bangla dates and special days.

### Fixed
- Hijri dates in Bangladesh were one day ahead of the national moon sighting.

## 0.4.1-dev

### Added
- Go quiet now: set your own length, from 5 minutes to 3 hours.

### Fixed
- The language button on the welcome page was cut off on some phones.
- Home ticks a prayer only when the phone really went quiet for it.
- Sessions you start are named in the current language.
- "Today" was cut off in the weekly history.

## 0.4.0-dev

### Changed
- Whole app redesigned: cream, forest green and gold, with Bangla typefaces, numerals and parts of the day.
- New logo and launcher icon: one line that runs from the phone's edge into a minaret, a dome and a mihrab.
- Prayer times are edited on their own page, which states exactly when the phone will be quiet.
- History lists quiet sessions day by day with a weekly summary.

### Added
- Welcome page, a live "Your phone is quiet" page with time left, and quick 15, 30 and 60 minute sessions.
- Each saved mosque can be switched off without deleting it.

## 0.3.0-dev

### Added
- Setup checklist with a 1-minute test, replacing the Automation Health screen.
- Notification during quiet sessions with a "Restore sound now" button.
- Separate Jumu'ah time, and an on/off switch for each prayer.
- "I am at the mosque now" button to save a mosque's location.

### Changed
- New launcher icon and in-app logo: a muted phone inside a mosque. The old icon was cropped by round launchers.
- Bangla is the default language.
- New schedules wait for the user's Jamaat time (Maghrib follows Waqt). Jamaat times are never guessed.
- GPS mosque detection needs a one-minute stay and only acts around prayer times.

### Fixed
- Jamaat time and other prayer choices were lost the next day.
- A failed sound restore left the phone silent with no retry or warning.
- The next session silenced a phone the user had turned back on.
- A Vibrate profile made an already silent phone louder.
- Reopening the app inside a mosque restarted a session the user had ended.
- Adding an NFC tag turned off GPS detection for that mosque.
- The Back button closed the app, and History opened the wrong screen.
- Saving a prayer without a Jamaat time failed with no visible reason; the editor now shows one time field and a clear message.
- A wrong AM/PM choice is corrected for each prayer.
- Dark mode on Home, status bar icons and purple Material colours.
- After Isha, Home asked for setup instead of showing Fajr.

## [Unreleased] — Development branch

### Added
- Bilingual Compose app with Home, Prayer, Mosques, Activity, Settings, Active Session and Automation Health screens.
- Local Room persistence for mosque records, prayer schedules, automation sessions and event history.
- DataStore preferences for language, theme, calculation settings, location, sound profile and automation options.
- Adhan prayer-time calculation with calculation-method and Hanafi/Standard Asr options.
- Separate Waqt Start and manually entered Jamaat Time, trigger basis and configurable session duration.
- Exact-alarm prayer triggers, timed restoration alarms and reboot/time-change schedule recovery.
- Sound State Manager with overlapping session leases and user-override protection.
- Live active-session list, manual 30-minute quiet session, session cancellation and local activity history.
- GPS geofence entry/exit handling, mosque-specific QR generation/scanning, and foreground NFC tag registration/reading.
- Live automation-health checks for location, exact alarms, background location, NFC and active sessions.
- GitHub Actions unit-test/build workflow with debug APK artifact upload.

### Changed
- README and build guide now distinguish development-branch implementation from released builds.

### Validation status
- The base Android app build has passed CI previously.
- The latest mosque-detection and QR integration changes are still undergoing CI verification.
- Physical-device testing across Android versions and OEMs is outstanding.
- This development branch is not a production or Play Store release.

## Earlier UI foundation

- Initial Android Gradle project and Compose app shell.
- Home, Prayer, Mosques, History and Settings screens.
- Green-and-neutral light/dark theme and bilingual interface.
- Product blueprint, SRS, technical specification, database schema, UI/UX guidelines and user flows.
- Apache License 2.0 and contribution guidelines.
