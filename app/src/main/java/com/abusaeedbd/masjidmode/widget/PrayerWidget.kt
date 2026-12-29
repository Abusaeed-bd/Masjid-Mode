package com.abusaeedbd.masjidmode.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import com.abusaeedbd.masjidmode.MainActivity
import com.abusaeedbd.masjidmode.R
import com.abusaeedbd.masjidmode.automation.runAsync
import com.abusaeedbd.masjidmode.data.local.entity.AutomationSessionEntity
import com.abusaeedbd.masjidmode.data.preferences.SettingsDataStore
import com.abusaeedbd.masjidmode.data.repository.PrayerScheduleRepository
import com.abusaeedbd.masjidmode.data.repository.SessionRepository
import com.abusaeedbd.masjidmode.ui.*
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.first

/** What the home screen widget says. */
data class WidgetModel(
    val label: String,
    val title: String,
    val time: String,
    val leftLabel: String,
    /** The countdown runs to here; null when there is nothing to count to. */
    val countTo: Long?,
    /** Name, time and whether it is the next one. */
    val prayers: List<Triple<String, String, Boolean>>
) {
    companion object {
        fun of(
            prayers: List<PrayerScheduleUi>,
            session: AutomationSessionEntity?,
            now: LocalDateTime,
            zone: ZoneId,
            isBangla: Boolean
        ): WidgetModel {
            val next = nextPrayer(prayers, now.toLocalTime())
            val nextTime = next?.shownTime
            val strip = prayers.map { prayer ->
                Triple(prayerLabel(prayer.key, isBangla), prayer.shownTime?.let { shortClock(it, isBangla) } ?: "–", prayer.key == next?.key)
            }
            val left = uiText(isBangla, "left", "বাকি")
            if (session != null) {
                val end = Instant.ofEpochMilli(session.expiresAtEpochMillis).atZone(zone).toLocalTime()
                return WidgetModel(
                    sessionLabel(session, isBangla),
                    uiText(isBangla, "Phone is quiet", "ফোন এখন নীরব"),
                    uiText(isBangla, "Until ${shortClock(end, false)}", "${shortClock(end, true)} পর্যন্ত"),
                    left, session.expiresAtEpochMillis, strip
                )
            }
            if (next == null || nextTime == null) {
                return WidgetModel(
                    "Masjid Mode",
                    uiText(isBangla, "No prayer times yet", "নামাজের সময় এখনো নেই"),
                    uiText(isBangla, "Tap to set up", "সেট করতে চাপুন"),
                    "", null, emptyList()
                )
            }
            val date = if (nextTime.isAfter(now.toLocalTime())) now.toLocalDate() else now.toLocalDate().plusDays(1)
            return WidgetModel(
                if (next.usesJamaat && next.jamaat != null) uiText(isBangla, "Next Jamaat", "পরের জামাত") else uiText(isBangla, "Next prayer", "পরের নামাজ"),
                prayerLabel(next.key, isBangla),
                clock(nextTime, isBangla),
                left,
                date.atTime(nextTime).atZone(zone).toInstant().toEpochMilli(),
                strip
            )
        }
    }
}

enum class WidgetShape { SMALL, WIDE, FULL }

class PrayerWidget(
    context: Context,
    private val settings: SettingsDataStore,
    private val schedules: PrayerScheduleRepository,
    private val sessions: SessionRepository
) {
    private val appContext = context.applicationContext
    private val manager: AppWidgetManager? = AppWidgetManager.getInstance(appContext)
    private val component = ComponentName(appContext, NextPrayerWidget::class.java)

    /** False when the home screen cannot be asked, so the user has to add it by hand. */
    fun askToAdd(): Boolean = manager?.isRequestPinAppWidgetSupported == true && manager.requestPinAppWidget(component, null, null)

    suspend fun refresh() {
        val ids = manager?.getAppWidgetIds(component) ?: return
        if (ids.isEmpty()) return
        val prefs = settings.settings.first()
        val zone = ZoneId.of(prefs.timezoneId)
        val now = LocalDateTime.now(zone)
        val prayers = schedules.effectiveSchedules(now.toLocalDate(), prefs.ramadanPlan(now.toLocalDate())).map { it.toUiModel() }
        val session = sessions.activeSessionSnapshot().maxByOrNull { it.expiresAtEpochMillis }
        val model = WidgetModel.of(prayers, session, now, zone, prefs.language == "bn")
        ids.forEach { id -> manager.updateAppWidget(id, viewsFor(model, manager.getAppWidgetOptions(id))) }
        model.countTo?.let(::refreshAfter)
    }

    private fun viewsFor(model: WidgetModel, options: Bundle): RemoteViews {
        if (Build.VERSION.SDK_INT >= 31) {
            return RemoteViews(
                mapOf(
                    SizeF(110f, 60f) to widgetViews(appContext, model, WidgetShape.SMALL),
                    SizeF(240f, 60f) to widgetViews(appContext, model, WidgetShape.WIDE),
                    SizeF(240f, 150f) to widgetViews(appContext, model, WidgetShape.FULL)
                )
            )
        }
        val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
        val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 160)
        return widgetViews(appContext, model, if (width < 240) WidgetShape.SMALL else if (height < 150) WidgetShape.WIDE else WidgetShape.FULL)
    }

    /** Moves on to the next prayer when the countdown ends. Waits for the screen instead of waking the phone. */
    private fun refreshAfter(time: Long) {
        val pending = PendingIntent.getBroadcast(
            appContext, 0,
            Intent(appContext, NextPrayerWidget::class.java).setAction(NextPrayerWidget.ACTION_REFRESH),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarms = appContext.getSystemService(AlarmManager::class.java)
        val exact = Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()
        if (exact) alarms.setExact(AlarmManager.RTC, time + 1_000, pending) else alarms.set(AlarmManager.RTC, time + 1_000, pending)
    }
}

internal fun widgetViews(context: Context, model: WidgetModel, shape: WidgetShape): RemoteViews {
    val layout = if (shape == WidgetShape.SMALL) R.layout.widget_next_prayer_small else R.layout.widget_next_prayer
    return RemoteViews(context.packageName, layout).apply {
        setTextViewText(R.id.widget_label, model.label)
        setTextViewText(R.id.widget_title, model.title)
        setTextViewText(R.id.widget_time, model.time)
        setTextViewText(R.id.widget_left, model.leftLabel)
        setViewVisibility(R.id.widget_countdown, if (model.countTo == null) View.GONE else View.VISIBLE)
        model.countTo?.let {
            setChronometerCountDown(R.id.widget_chronometer, true)
            setChronometer(R.id.widget_chronometer, SystemClock.elapsedRealtime() + it - System.currentTimeMillis(), null, true)
        }
        // One row on the home screen has no room for a third line.
        if (shape == WidgetShape.WIDE) setViewVisibility(R.id.widget_label, View.GONE)
        if (shape != WidgetShape.SMALL) {
            val shown = shape == WidgetShape.FULL && model.prayers.size == COLUMNS.size
            setViewVisibility(R.id.widget_strip, if (shown) View.VISIBLE else View.GONE)
            if (shown) model.prayers.zip(COLUMNS).forEach { (prayer, column) ->
                val (name, time, isNext) = prayer
                setTextViewText(column.name, name)
                setTextViewText(column.time, time)
                setInt(column.box, "setBackgroundResource", if (isNext) R.drawable.widget_next else 0)
                setTextColor(column.name, context.getColor(if (isNext) R.color.widget_gold else R.color.widget_muted))
            }
        }
        setOnClickPendingIntent(
            android.R.id.background,
            PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
    }
}

private class Column(val box: Int, val name: Int, val time: Int)

private val COLUMNS = listOf(
    Column(R.id.widget_box_1, R.id.widget_name_1, R.id.widget_time_1),
    Column(R.id.widget_box_2, R.id.widget_name_2, R.id.widget_time_2),
    Column(R.id.widget_box_3, R.id.widget_name_3, R.id.widget_time_3),
    Column(R.id.widget_box_4, R.id.widget_name_4, R.id.widget_time_4),
    Column(R.id.widget_box_5, R.id.widget_name_5, R.id.widget_time_5)
)

class NextPrayerWidget : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_REFRESH) runAsync(context) { it.widget.refresh() } else super.onReceive(context, intent)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        runAsync(context) { it.widget.refresh() }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) =
        runAsync(context) { it.widget.refresh() }

    companion object {
        const val ACTION_REFRESH = "com.abusaeedbd.masjidmode.action.REFRESH_WIDGET"
    }
}
