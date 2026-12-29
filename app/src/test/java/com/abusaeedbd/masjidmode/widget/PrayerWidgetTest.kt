package com.abusaeedbd.masjidmode.widget

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import com.abusaeedbd.masjidmode.R
import com.abusaeedbd.masjidmode.data.local.entity.AutomationSessionEntity
import com.abusaeedbd.masjidmode.ui.PrayerScheduleUi
import java.io.File
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi", application = Application::class)
class PrayerWidgetTest {
    private val zone = ZoneId.systemDefault()
    private fun jamaat(key: String, hour: Int, minute: Int) = PrayerScheduleUi(key, jamaat = LocalTime.of(hour, minute), usesJamaat = true, offsetMinutes = 5)
    private val prayers = listOf(
        jamaat("FAJR", 6, 10), jamaat("DHUHR", 13, 30), jamaat("ASR", 16, 5),
        PrayerScheduleUi("MAGHRIB", LocalTime.of(17, 28)), jamaat("ISHA", 19, 45)
    )

    private fun at(hour: Int, minute: Int) = LocalDateTime.now().withHour(hour).withMinute(minute).withSecond(0).withNano(0)
    private fun model(now: LocalDateTime, session: AutomationSessionEntity? = null, bangla: Boolean = true) = WidgetModel.of(prayers, session, now, zone, bangla)
    private fun millis(time: LocalDateTime) = time.atZone(zone).toInstant().toEpochMilli()

    @Test
    fun countsToTheNextJamaat() {
        val model = model(at(18, 25))
        assertEquals("এশা", model.title)
        assertEquals(millis(at(19, 45)), model.countTo)
        assertEquals(listOf(false, false, false, false, true), model.prayers.map { it.third })
        // After Isha it is tomorrow's Fajr.
        assertEquals(millis(at(6, 10).plusDays(1)), model(at(21, 0)).countTo)
        assertNull(WidgetModel.of(emptyList(), null, at(9, 0), zone, true).countTo)
    }

    @Test
    fun showsTheQuietSession() {
        val start = at(17, 28)
        val session = AutomationSessionEntity(1, "PRAYER", "MAGHRIB", "MAGHRIB", "SILENT", 2, 0, millis(start), millis(start.plusMinutes(30)), "ACTIVE")
        val model = model(start.plusMinutes(5), session)
        assertEquals("ফোন এখন নীরব", model.title)
        assertEquals("৫:৫৮ পর্যন্ত", model.time)
        assertEquals(millis(start.plusMinutes(30)), model.countTo)
        draw("14-widget-quiet", model.copy(countTo = System.currentTimeMillis() + 25 * 60_000), WidgetShape.FULL, 340, 164)
    }

    @Test
    fun everyShapeFits() {
        val soon = model(at(18, 25)).copy(countTo = System.currentTimeMillis() + 80 * 60_000)
        draw("14-widget-full", soon, WidgetShape.FULL, 340, 164)
        draw("14-widget-wide", soon, WidgetShape.WIDE, 340, 96)
        draw("14-widget-small", soon, WidgetShape.SMALL, 160, 130)
        draw("14-widget-empty", WidgetModel.of(emptyList(), null, at(9, 0), zone, true), WidgetShape.FULL, 340, 164)
        draw("14-widget-en", model(at(12, 0), bangla = false).copy(countTo = System.currentTimeMillis() + 90 * 60_000), WidgetShape.FULL, 340, 164)
    }

    private fun draw(name: String, model: WidgetModel, shape: WidgetShape, width: Int, height: Int) {
        val context = RuntimeEnvironment.getApplication()
        val density = context.resources.displayMetrics.density
        val view = widgetViews(context, model, shape).apply(context, FrameLayout(context))
        assertEquals(model.title, view.findViewById<TextView>(R.id.widget_title).text.toString())
        val w = (width * density).toInt()
        val h = (height * density).toInt()
        view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        view.layout(0, 0, w, h)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        File("build/screens/$name.png").apply { parentFile?.mkdirs() }
            .outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
