package com.abusaeedbd.masjidmode.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.abusaeedbd.masjidmode.data.local.entity.AutomationEventEntity
import com.abusaeedbd.masjidmode.data.local.entity.AutomationSessionEntity
import com.abusaeedbd.masjidmode.data.local.entity.MosqueEntity
import com.abusaeedbd.masjidmode.data.preferences.UserSettings
import com.abusaeedbd.masjidmode.domain.calendar.MoonCalendar
import com.abusaeedbd.masjidmode.domain.prayer.PrayerTimeCalculator
import com.abusaeedbd.masjidmode.domain.ramadan.FastDay
import com.abusaeedbd.masjidmode.domain.ramadan.RamadanPlan
import com.abusaeedbd.masjidmode.feature.calendar.CalendarScreen
import com.abusaeedbd.masjidmode.feature.history.HistoryScreen
import com.abusaeedbd.masjidmode.feature.ramadan.RamadanActions
import com.abusaeedbd.masjidmode.feature.ramadan.RamadanScreen
import com.abusaeedbd.masjidmode.feature.home.HomeScreen
import com.abusaeedbd.masjidmode.feature.mosque.DetectionProblem
import com.abusaeedbd.masjidmode.feature.mosque.MosqueActions
import com.abusaeedbd.masjidmode.feature.mosque.MosquesScreen
import com.abusaeedbd.masjidmode.feature.prayer.PrayerEditorScreen
import com.abusaeedbd.masjidmode.feature.prayer.PrayerScreen
import com.abusaeedbd.masjidmode.feature.qibla.Heading
import com.abusaeedbd.masjidmode.feature.qibla.QiblaScreen
import com.abusaeedbd.masjidmode.feature.qibla.directionText
import com.abusaeedbd.masjidmode.feature.quiet.QuietScreen
import com.abusaeedbd.masjidmode.feature.settings.SettingsActions
import com.abusaeedbd.masjidmode.feature.settings.SettingsScreen
import com.abusaeedbd.masjidmode.feature.setup.SetupScreen
import com.abusaeedbd.masjidmode.feature.setup.SetupStep
import com.abusaeedbd.masjidmode.domain.share.SharedTimes
import com.abusaeedbd.masjidmode.feature.share.ReceivedTimesScreen
import com.abusaeedbd.masjidmode.feature.share.ShareScreen
import com.abusaeedbd.masjidmode.feature.welcome.OpeningScreen
import com.abusaeedbd.masjidmode.feature.welcome.WelcomeScreen
import com.abusaeedbd.masjidmode.ui.components.BottomNavigation
import com.abusaeedbd.masjidmode.ui.theme.LocalAppColors
import com.abusaeedbd.masjidmode.update.AppUpdate
import com.abusaeedbd.masjidmode.update.UpdateProblem
import com.abusaeedbd.masjidmode.update.UpdateState
import com.abusaeedbd.masjidmode.ui.theme.MasjidModeTheme
import java.io.File
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Draws every screen with sample data, so a broken picture, font or layout fails the build. Images go to build/screens. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi", application = android.app.Application::class)
class ScreensTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val now = LocalDateTime.of(2026, 12, 28, 18, 30)
    private val prayers = listOf(
        PrayerScheduleUi("FAJR", LocalTime.of(5, 28), jamaat = LocalTime.of(6, 10), usesJamaat = true, offsetMinutes = 5),
        PrayerScheduleUi("DHUHR", LocalTime.of(12, 9), jamaat = LocalTime.of(13, 30), usesJamaat = true, offsetMinutes = 5),
        PrayerScheduleUi("JUMUAH", LocalTime.of(12, 9), usesJamaat = true, offsetMinutes = 5, durationMinutes = 60),
        PrayerScheduleUi("ASR", LocalTime.of(15, 51), jamaat = LocalTime.of(16, 15), usesJamaat = true, isEnabled = false),
        PrayerScheduleUi("MAGHRIB", LocalTime.of(17, 27)),
        PrayerScheduleUi("ISHA", LocalTime.of(18, 48), jamaat = LocalTime.of(20, 0), usesJamaat = true, offsetMinutes = 5)
    )
    private val today = prayers.filter { it.key != "JUMUAH" }

    private fun session(label: String, minutesAgo: Long, length: Long, status: String = "COMPLETED", override: Boolean = false): AutomationSessionEntity {
        val start = now.minusMinutes(minutesAgo).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        return AutomationSessionEntity(0, "PRAYER", label, label, "SILENT", 2, 0, start, start + length * 60_000, status, override)
    }

    private fun draw(name: String, dark: Boolean = false, page: AppPage? = null, isBangla: Boolean = true, content: @Composable () -> Unit) {
        compose.setContent {
            MasjidModeTheme(dark) {
                Box(Modifier.fillMaxSize().background(LocalAppColors.current.background)) {
                    content()
                    if (page != null) Box(Modifier.align(Alignment.BottomCenter)) { BottomNavigation(page, isBangla) {} }
                }
            }
        }
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(Canvas(bitmap)) }
        val file = File("build/screens/$name.png").apply { parentFile?.mkdirs() }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Composable
    private fun Home(isBangla: Boolean, stepsLeft: Int, timer: Boolean = false, update: Boolean = false) = HomeScreen(
        96.dp, isBangla, now, today, setOf("FAJR", "MAGHRIB"), MoonCalendar(-1), if (isBangla) "আর ৪৩ দিন" else "In 43 days", directionText(278f, isBangla), automationOn = true, setupStepsLeft = stepsLeft, session = null,
        onOpenSetup = {}, onOpenPrayer = {}, onOpenQuiet = {}, onOpenRamadan = {}, onOpenCalendar = {}, onOpenQibla = {}, onQuietFor = {}, timerOpenAtFirst = timer, updateReady = update
    )

    @Test fun welcome() = draw("1-welcome") { WelcomeScreen(true, {}, {}) }

    /** The height of a real phone where the second button was once cut off. */
    @Test
    @Config(qualifiers = "w360dp-h740dp-xhdpi")
    fun welcomeOnAShorterPhone() = draw("1-welcome-short") { WelcomeScreen(true, {}, {}) }

    @Test
    @Config(qualifiers = "w360dp-h740dp-xhdpi")
    fun welcomeWithLargeText() {
        org.robolectric.RuntimeEnvironment.setFontScale(1.3f)
        draw("1-welcome-large") { WelcomeScreen(false, {}, {}) }
    }

    @Test fun setup() = draw("2-setup", page = AppPage.SETUP) {
        SetupScreen(96.dp, true, listOf(
            SetupStep("আপনার লোকেশন", "নামাজের সময় হিসাব করতে। এই ফোনেই থাকে।", true, "") {},
            SetupStep("নীরব করার অনুমতি", "তালিকা থেকে Masjid Mode চালু করুন।", true, "") {},
            SetupStep("ঠিক সময়ে চালু হওয়া", "সময়মতো নীরব হতে ও ফিরতে।", true, "") {},
            SetupStep("নোটিফিকেশন", "ফোন নীরব থাকলে জানাতে।", true, "") {},
            SetupStep("ব্যাটারির অনুমতি", "ব্যাটারি সেভার যেন অ্যাপ না থামায়।", false, "পেছনে চলার অনুমতি দিন") {},
            SetupStep("জামাতের সময়", "আপনার মসজিদের সময় একবার দিন।", true, "") {},
            SetupStep("অটোমেশন চালু", "সব শেষে একবার চালু করুন।", true, "") {}
        ), true, {}, {}, {})
    }

    @Test fun opening() = draw("0-opening") { OpeningScreen(true, false) {} }

    @Test fun openingDark() = draw("0-opening-dark", dark = true) { OpeningScreen(true, true) {} }

    @Test fun homeDark() = draw("3-home-dark", dark = true, page = AppPage.HOME) { Home(true, 0) }

    @Test fun home() = draw("3-home", page = AppPage.HOME) { Home(true, 0) }

    @Test fun homeTimer() = draw("3-home-timer", page = AppPage.HOME) { Home(true, 0, timer = true) }

    @Test fun homeTimerDark() = draw("3-home-timer-dark", dark = true) { Home(false, 0, timer = true) }

    @Test fun homeDarkEnglish() = draw("3-home-dark-en", dark = true, page = AppPage.HOME, isBangla = false) { Home(false, 2) }

    @Test fun prayer() = draw("4-prayer", page = AppPage.PRAYER) { PrayerScreen(96.dp, true, prayers, "ISHA", true, true, {}, {}, {}, { _, _ -> }) }

    private val jamaat = mapOf(
        "FAJR" to LocalTime.of(6, 10), "DHUHR" to LocalTime.of(13, 30), "JUMUAH" to LocalTime.of(13, 15), "ASR" to LocalTime.of(16, 5), "ISHA" to LocalTime.of(19, 45)
    )

    private fun share(name: String, dark: Boolean, isBangla: Boolean, times: Map<String, LocalTime>) = draw(name, dark, AppPage.SHARE, isBangla) {
        ShareScreen(96.dp, isBangla, times, false, now.toLocalDate(), listOf("টাউন জামে মসজিদ", "Office Mosque Corner"), {}, {}, {}, {})
    }

    @Test
    @Config(qualifiers = "w390dp-h1160dp-xhdpi")
    fun shareTimes() = share("15-share", false, true, jamaat)

    @Test fun shareDark() = share("15-share-dark", true, false, jamaat)

    @Test fun shareEmpty() = share("15-share-empty", false, true, emptyMap())

    private fun received(name: String, dark: Boolean, sent: java.time.LocalDate) = draw(name, dark, AppPage.RECEIVED) {
        val shared = SharedTimes("টাউন জামে মসজিদ", sent, false, jamaat)
        ReceivedTimesScreen(96.dp, true, shared, jamaat + mapOf("FAJR" to LocalTime.of(6, 0), "ASR" to LocalTime.of(16, 15)) - "JUMUAH", now.toLocalDate(), {}, {})
    }

    @Test fun received() = received("16-received", false, now.toLocalDate())

    @Test fun receivedOldDark() = received("16-received-old", true, now.toLocalDate().minusDays(40))

    @Test fun editor() = draw("5-editor", page = AppPage.EDITOR) { PrayerEditorScreen(96.dp, true, prayers[0], {}, {}) }

    @Test fun editorDark() = draw("5-editor-dark", dark = true) { PrayerEditorScreen(96.dp, true, prayers[2], {}, {}) }

    @Test fun quiet() {
        val start = System.currentTimeMillis() - 12 * 60_000
        val running = AutomationSessionEntity(1, "PRAYER", "x", "ISHA", "SILENT", 2, 0, start, start + 30 * 60_000)
        // The page ticks every second, so the clock must not wait for it to become idle.
        compose.mainClock.autoAdvance = false
        draw("6-quiet") { QuietScreen(true, running) {} }
    }

    private fun ramadan(time: LocalDateTime, isBangla: Boolean, dark: Boolean, name: String) {
        val month = MoonCalendar(-1).ramadanNear(time.toLocalDate())
        val fasts = (0 until month.length).map {
            FastDay.from(it + 1, PrayerTimeCalculator().calculate(23.7806, 90.4074, month.first.plusDays(it.toLong()), "Asia/Dhaka"))
        }
        val plan = RamadanPlan(month, true, 120, mapOf("FAJR" to "05:40", "ISHA" to "20:00"))
        draw(name, dark) {
            RamadanScreen(96.dp, isBangla, time, plan, fasts, prayers, 6, true, true, RamadanActions({ _, _ -> }, { _, _ -> }, {}, {}, {}, {}, {}))
        }
    }

    @Test
    @Config(qualifiers = "w390dp-h3000dp-xhdpi")
    fun ramadanBefore() = ramadan(now, true, false, "10-ramadan-before")

    @Test
    @Config(qualifiers = "w390dp-h3000dp-xhdpi")
    fun ramadanDuring() = ramadan(LocalDateTime.of(2027, 2, 15, 15, 20), false, true, "10-ramadan-during")

    @Test
    @Config(qualifiers = "w390dp-h3000dp-xhdpi")
    fun ramadanMoonNight() = ramadan(LocalDateTime.of(2027, 3, 9, 18, 40), true, false, "10-ramadan-moon")

    @Test
    @Config(qualifiers = "w390dp-h1000dp-xhdpi")
    fun calendar() = draw("11-calendar", page = AppPage.CALENDAR) { CalendarScreen(96.dp, true, now.toLocalDate(), MoonCalendar(-1)) {} }

    @Test
    @Config(qualifiers = "w360dp-h1000dp-xhdpi")
    fun calendarDarkEnglish() = draw("11-calendar-dark", dark = true) { CalendarScreen(96.dp, false, now.toLocalDate().plusDays(43), MoonCalendar(-1)) {} }

    @Test fun mosques() = draw("7-mosques", page = AppPage.MOSQUES) {
        MosquesScreen(
            96.dp, true,
            listOf(MosqueEntity(1, "বাসার পাশের মসজিদ", latitude = 1.0, longitude = 1.0), MosqueEntity(2, "অফিসের মসজিদ", isEnabled = false)),
            null, true, mosqueActions, now.toLocalDate(), listOf(sighting(1, 320, "INSIDE")), null
        )
    }

    private val mosqueActions = MosqueActions({}, {}, {}, { _, _ -> }, {}, {}, {}, {})

    private fun sighting(mosque: Long, minutesAgo: Long, result: String, details: String? = null) = AutomationEventEntity(
        eventType = "MOSQUE_CHECK", sourceType = "mosque:$mosque", result = result, details = details,
        eventTimestampEpochMillis = now.minusMinutes(minutesAgo).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    )

    private fun townMosques(name: String, dark: Boolean, problem: DetectionProblem?) = draw(name, dark, AppPage.MOSQUES) {
        MosquesScreen(
            96.dp, true,
            listOf(MosqueEntity(1, "টাউন জামে মসজিদ", latitude = 1.0, longitude = 1.0), MosqueEntity(2, "Office Mosque Corner", latitude = 1.0, longitude = 1.0)),
            null, true, mosqueActions, now.toLocalDate(),
            listOf(sighting(1, 305, "INSIDE"), sighting(2, 62, "OUTSIDE", "1840")), problem
        )
    }

    @Test fun mosqueSightings() = townMosques("7-mosques-gps", false, null)

    @Test fun mosqueProblem() = townMosques("7-mosques-problem", true, DetectionProblem.PERMISSION)

    @Test
    @Config(qualifiers = "w390dp-h1160dp-xhdpi")
    fun mosqueOpen() {
        townMosques("7-mosques-gps", false, null)
        compose.onNodeWithText("টাউন জামে মসজিদ").performClick()
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(Canvas(bitmap)) }
        java.io.File("build/screens/7-mosque-open.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun history() = draw("8-history", page = AppPage.HISTORY) {
        HistoryScreen(
            96.dp, true, now.toLocalDate(),
            listOf(session("MAGHRIB", 63, 30), session("DHUHR", 305, 30, override = true), session("FAJR", 745, 30), session("ISHA", 1355, 30), session("ASR", 1580, 30, "CANCELLED")),
            listOf(AutomationEventEntity(1, null, "PRAYER_MISSED", "PRAYER", now.minusMinutes(175).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), "FAILED", "ASR"))
        )
    }

    @Test fun historyEnglish() = draw("8-history-en") {
        val manual = session("MANUAL", 10, 1).copy(sourceType = "MANUAL")
        HistoryScreen(96.dp, false, now.toLocalDate(), listOf(manual, session("FAJR", 745, 30)), emptyList())
    }

    private val settingsActions = SettingsActions({}, { _, _ -> }, {}, { _, _ -> }, {}, {}, {}, {}, {}, { _, _ -> }, {}, {}, {}, {}, {})

    @Test
    @Config(qualifiers = "w390dp-h1200dp-xhdpi")
    fun settings() = draw("9-settings", page = AppPage.SETTINGS) {
        SettingsScreen(96.dp, true, UserSettings(latitude = 24.0, longitude = 88.0, prayerAutomationEnabled = true), true, "0.7.0", UpdateState.UpToDate, settingsActions)
    }

    private val newer = AppUpdate(10, "0.8.0", "• রিস্টার্টের পর আরও নির্ভরযোগ্য\n• ছোট কয়েকটি ত্রুটি ঠিক হয়েছে", "", 13_700_000, null)

    private fun settingsWith(name: String, state: UpdateState) = draw(name, page = AppPage.SETTINGS) {
        SettingsScreen(96.dp, true, UserSettings(latitude = 24.0, longitude = 88.0, prayerAutomationEnabled = true, hijriAdjustmentDays = -1), true, "0.7.0", state, settingsActions)
    }

    private fun qibla(name: String, heading: Heading, dark: Boolean = false, isBangla: Boolean = true, bearing: Float? = 278f) =
        draw(name, dark, AppPage.QIBLA, isBangla) { QiblaScreen(96.dp, isBangla, bearing, heading, {}, {}) }

    @Test fun qiblaTurn() = qibla("13-qibla-turn", Heading.Known(320f, true))

    @Test fun qiblaFound() = qibla("13-qibla-found", Heading.Known(277f, true))

    @Test fun qiblaDarkUnsure() = qibla("13-qibla-dark", Heading.Known(200f, false), dark = true, isBangla = false)

    @Test fun qiblaWithoutCompass() = qibla("13-qibla-none", Heading.Missing)

    @Test fun qiblaWithoutLocation() = qibla("13-qibla-location", Heading.Missing, bearing = null)

    /** Three prayer cards in a row are tight on a narrow phone with large text. */
    @Test
    @Config(qualifiers = "w360dp-h1000dp-xhdpi")
    fun homeWithLargeText() {
        org.robolectric.RuntimeEnvironment.setFontScale(1.3f)
        draw("3-home-large", page = AppPage.HOME) { Home(true, 0) }
    }

    @Test fun homeUpdate() = draw("12-home-update", page = AppPage.HOME) { Home(true, 0, update = true) }

    @Test fun updateAvailable() = settingsWith("12-update-available", UpdateState.Available(newer))

    @Test fun updateDownloading() = settingsWith("12-update-downloading", UpdateState.Downloading(newer, 64))

    @Test fun updateOtherKey() = settingsWith("12-update-other-key", UpdateState.Failed(UpdateProblem.OTHER_KEY, newer))

    @Test fun settingsDark() = draw("9-settings-dark", dark = true, page = AppPage.SETTINGS) {
        SettingsScreen(96.dp, true, UserSettings(isDarkTheme = true), false, "0.7.0", UpdateState.Idle, settingsActions)
    }
}
