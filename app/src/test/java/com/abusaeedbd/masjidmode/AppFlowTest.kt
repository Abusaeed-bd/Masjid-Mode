package com.abusaeedbd.masjidmode

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import com.abusaeedbd.masjidmode.data.backup.Backup
import com.abusaeedbd.masjidmode.data.local.entity.MosqueEntity
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Runs the real app from first launch through every page. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
class AppFlowTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun waitFor(text: String) = compose.waitUntilAtLeastOneExists(hasText(text, substring = true), 15_000)

    /** The navigation bar is drawn last, so its label is the last match. */
    private fun openTab(label: String) = compose.onAllNodesWithText(label).onLast().performClick()

    private fun picture(name: String) {
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(Canvas(bitmap)) }
        val file = File("build/screens/$name.png").apply { parentFile?.mkdirs() }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun firstLaunchToEveryPage() {
        waitFor("শুরু করুন")
        compose.onAllNodesWithText("শুরু করুন").onFirst().performClick()
        waitFor("আপনার লোকেশন")
        picture("flow-1-setup")

        openTab("নামাজ")
        waitFor("যোহর")
        picture("flow-2-prayer")
        compose.onAllNodesWithText("যোহর").onFirst().performClick()
        waitFor("সংরক্ষণ করুন")

        // Saving without a Jamaat time says why.
        compose.onAllNodesWithText("সংরক্ষণ করুন").onFirst().performScrollTo().performClick()
        waitFor("আগে সময় দিন।")

        // Following Waqt needs no time, so it saves and returns to the list.
        compose.onAllNodesWithText("ওয়াক্ত অনুযায়ী").onFirst().performScrollTo().performClick()
        compose.onAllNodesWithText("সংরক্ষণ করুন").onFirst().performScrollTo().performClick()
        waitFor("যোহর প্রতিদিনের জন্য সংরক্ষিত হয়েছে।")
        picture("flow-3-saved")

        openTab("মসজিদ")
        waitFor("আমি এখন মসজিদে আছি")
        openTab("ইতিহাস")
        waitFor("এখনো কিছু নেই")
        openTab("সেটিংস")
        waitFor("ডার্ক মোড")
        picture("flow-4-settings")
        openTab("হোম")
        waitFor("অ্যাপ এখনো চালু হয়নি")
        picture("flow-5-home")

        // The button can sit under the navigation bar here, so it is pressed directly.
        // One minute more than the first suggestion, 45.
        compose.onAllNodesWithText("নিজে সময় ঠিক করুন").onFirst().performSemanticsAction(SemanticsActions.OnClick)
        waitFor("৪৫ মিনিট")
        // Opening scrolls the timer clear of the navigation bar, so a real touch must reach it.
        compose.onNodeWithContentDescription("এক মিনিট বেশি").performClick()
        waitFor("৪৬ মিনিট")
        picture("flow-6-timer")

        // Ramadan: the choice is saved and read back.
        compose.onAllNodesWithText("রমজান").onFirst().performSemanticsAction(SemanticsActions.OnClick)
        waitFor("তারাবি মোড")
        compose.onNodeWithContentDescription("এক পারা বেশি").performSemanticsAction(SemanticsActions.OnClick)
        waitFor("১ / ৩০ পারা")
        openTab("হোম")
        compose.onAllNodesWithText("কিবলা").onFirst().performSemanticsAction(SemanticsActions.OnClick)
        waitFor("আপনার লোকেশন দরকার")
        openTab("হোম")
        compose.onAllNodesWithText("ক্যালেন্ডার").onFirst().performSemanticsAction(SemanticsActions.OnClick)
        waitFor("হিজরি তারিখ চাঁদ দেখার")
        compose.onNodeWithContentDescription("পরের মাস").performSemanticsAction(SemanticsActions.OnClick)
        waitFor("আজকের তারিখে যান")

        // A backup brings back what was changed or deleted after it was made.
        val container = (compose.activity.application as MasjidModeApplication).container
        runBlocking {
            container.mosques.add(MosqueEntity(name = "Baitul Aman", latitude = 24.0, longitude = 88.5))
            val file = container.backups.create().toJson()
            container.mosques.remove(container.mosques.mosques.first().single().id)
            container.settings.updateKhatam(1448, 9)
            container.settings.updateLanguage("en")
            container.backups.restore(Backup.parse(file))
            assertEquals("Baitul Aman", container.mosques.mosques.first().single().name)
            assertEquals(1, container.settings.settings.first().khatamJuz)
            assertEquals("bn", container.settings.settings.first().language)

            // Turning a prayer's notice off removes its alarm and keeps the others.
            suspend fun reminders(): Set<String> {
                container.prayerAutomationPlanner.rebuildNextDays()
                val alarms = org.robolectric.Shadows.shadowOf(compose.activity.getSystemService(android.app.AlarmManager::class.java)).scheduledAlarms
                return alarms.mapNotNull { it.operation }
                    .map { org.robolectric.Shadows.shadowOf(it).savedIntent }
                    .filter { it.action == com.abusaeedbd.masjidmode.automation.PrayerReminderAlarms.ACTION }
                    .mapNotNull { it.data?.lastPathSegment }.toSet()
            }
            container.settings.updateLocation(23.78, 90.4, "Asia/Dhaka")
            assertEquals(true, "MAGHRIB" in reminders())
            container.settings.updateReminders(true, setOf("MAGHRIB"))
            assertEquals(false, "MAGHRIB" in reminders())
            assertEquals(setOf("MAGHRIB"), container.settings.settings.first().remindersOff)
            assertEquals("WAQT_START", container.prayerSchedules.templates().first { it.prayerName == "DHUHR" }.triggerBasis)
        }

        // A link from someone else is only used after the user agrees.
        val link = "masjidmode://times?v=1&n=Town+Mosque&d=2026-12-30&dhuhr=1345&isha=2000"
        compose.runOnUiThread {
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
                .callActivityOnNewIntent(compose.activity, android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(link)))
        }
        waitFor("Town Mosque")
        fun dhuhr() = runBlocking { container.prayerSchedules.templates().first { it.prayerName == "DHUHR" } }
        assertEquals(null, dhuhr().jamaatTime)
        compose.onAllNodesWithText("এই সময়গুলো বসান").onFirst().performSemanticsAction(SemanticsActions.OnClick)
        waitFor("সময় বসেছে")
        assertEquals("13:45", dhuhr().jamaatTime)
        assertEquals("JAMAAT_TIME", dhuhr().triggerBasis)
        assertEquals(5, dhuhr().offsetMinutes)
    }
}
