package com.abusaeedbd.masjidmode.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.abusaeedbd.masjidmode.data.local.entity.AutomationSessionEntity
import com.abusaeedbd.masjidmode.data.local.entity.MosqueEntity
import com.abusaeedbd.masjidmode.data.preferences.UserSettings
import com.abusaeedbd.masjidmode.feature.history.HistoryScreen
import com.abusaeedbd.masjidmode.feature.home.HomeScreen
import com.abusaeedbd.masjidmode.feature.mosque.MosqueActions
import com.abusaeedbd.masjidmode.feature.mosque.MosquesScreen
import com.abusaeedbd.masjidmode.feature.prayer.PrayerEditorScreen
import com.abusaeedbd.masjidmode.feature.prayer.PrayerScreen
import com.abusaeedbd.masjidmode.feature.quiet.QuietScreen
import com.abusaeedbd.masjidmode.feature.settings.SettingsActions
import com.abusaeedbd.masjidmode.feature.settings.SettingsScreen
import com.abusaeedbd.masjidmode.feature.setup.SetupScreen
import com.abusaeedbd.masjidmode.feature.setup.SetupStep
import com.abusaeedbd.masjidmode.feature.welcome.WelcomeScreen
import com.abusaeedbd.masjidmode.ui.theme.LocalAppColors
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

    private fun draw(name: String, dark: Boolean = false, content: @Composable () -> Unit) {
        compose.setContent {
            MasjidModeTheme(dark) {
                Box(Modifier.fillMaxSize().background(LocalAppColors.current.background)) { content() }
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
    private fun Home(isBangla: Boolean, stepsLeft: Int, timer: Boolean = false) = HomeScreen(
        88.dp, isBangla, now, today, setOf("FAJR", "MAGHRIB"), 0, automationOn = true, setupStepsLeft = stepsLeft, session = null,
        onOpenSetup = {}, onOpenPrayer = {}, onOpenQuiet = {}, onQuietFor = {}, timerOpenAtFirst = timer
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

    @Test fun setup() = draw("2-setup") {
        SetupScreen(88.dp, true, List(6) { SetupStep("জামাতের সময়", "আপনার মসজিদের সময় একবার দিন।", it < 4, "জামাতের সময় দিন") {} }, true, {}, {})
    }

    @Test fun home() = draw("3-home") { Home(true, 0) }

    @Test fun homeTimer() = draw("3-home-timer") { Home(true, 0, timer = true) }

    @Test fun homeTimerDark() = draw("3-home-timer-dark", dark = true) { Home(false, 0, timer = true) }

    @Test fun homeDarkEnglish() = draw("3-home-dark-en", dark = true) { Home(false, 2) }

    @Test fun prayer() = draw("4-prayer") { PrayerScreen(88.dp, true, prayers, "ISHA", true, {}, { _, _ -> }) }

    @Test fun editor() = draw("5-editor") { PrayerEditorScreen(88.dp, true, prayers[0], {}, {}) }

    @Test fun editorDark() = draw("5-editor-dark", dark = true) { PrayerEditorScreen(88.dp, true, prayers[2], {}, {}) }

    @Test fun quiet() {
        val start = System.currentTimeMillis() - 12 * 60_000
        val running = AutomationSessionEntity(1, "PRAYER", "x", "ISHA", "SILENT", 2, 0, start, start + 30 * 60_000)
        // The page ticks every second, so the clock must not wait for it to become idle.
        compose.mainClock.autoAdvance = false
        draw("6-quiet") { QuietScreen(true, running) {} }
    }

    @Test fun mosques() = draw("7-mosques") {
        MosquesScreen(
            88.dp, true,
            listOf(MosqueEntity(1, "বাসার পাশের মসজিদ", latitude = 1.0, longitude = 1.0), MosqueEntity(2, "অফিসের মসজিদ", isEnabled = false)),
            null, true, MosqueActions({}, {}, {}, { _, _ -> }, {}, {})
        )
    }

    @Test fun history() = draw("8-history") {
        HistoryScreen(
            88.dp, true, now.toLocalDate(),
            listOf(session("MAGHRIB", 63, 30), session("DHUHR", 305, 30, override = true), session("FAJR", 745, 30), session("ISHA", 1355, 30), session("ASR", 1580, 30, "CANCELLED")),
            emptyList()
        )
    }

    @Test fun historyEnglish() = draw("8-history-en") {
        val manual = session("MANUAL", 10, 1).copy(sourceType = "MANUAL")
        HistoryScreen(88.dp, false, now.toLocalDate(), listOf(manual, session("FAJR", 745, 30)), emptyList())
    }

    private val settingsActions = SettingsActions({}, { _, _ -> }, {}, { _, _ -> }, {}, {}, {}, {}, {})

    @Test fun settings() = draw("9-settings") {
        SettingsScreen(88.dp, true, UserSettings(latitude = 24.0, longitude = 88.0, prayerAutomationEnabled = true), true, settingsActions)
    }

    @Test fun settingsDark() = draw("9-settings-dark", dark = true) {
        SettingsScreen(88.dp, true, UserSettings(isDarkTheme = true), false, settingsActions)
    }
}
