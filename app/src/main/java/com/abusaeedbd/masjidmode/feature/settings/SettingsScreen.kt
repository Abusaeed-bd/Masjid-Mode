package com.abusaeedbd.masjidmode.feature.settings

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.abusaeedbd.masjidmode.R
import com.abusaeedbd.masjidmode.ui.*
import com.abusaeedbd.masjidmode.ui.components.*
import com.abusaeedbd.masjidmode.ui.theme.*
import com.abusaeedbd.masjidmode.data.preferences.UserSettings
import com.abusaeedbd.masjidmode.data.repository.PrayerScheduleRepository
import com.abusaeedbd.masjidmode.update.AppUpdate
import com.abusaeedbd.masjidmode.update.UpdateState
import java.time.LocalDate

private enum class Picker { SOUND, METHOD, ASR, LATITUDE, HIJRI, LANGUAGE }

class SettingsActions(
    val setAutomation: (Boolean) -> Unit,
    val setSound: (profile: String, restore: Boolean) -> Unit,
    val refreshLocation: () -> Unit,
    val setCalculation: (method: String, asr: String) -> Unit,
    val setHighLatitudeRule: (String) -> Unit,
    val setHijriAdjustment: (Int) -> Unit,
    val setLanguage: (String) -> Unit,
    val setDarkTheme: (Boolean) -> Unit,
    val openSetup: () -> Unit,
    val setReminders: (enabled: Boolean, off: Set<String>) -> Unit,
    val addWidget: () -> Unit,
    val saveBackup: () -> Unit,
    val restoreBackup: () -> Unit,
    val checkUpdate: () -> Unit,
    val installUpdate: (AppUpdate) -> Unit
)

@Composable
fun SettingsScreen(bottom: Dp, isBangla: Boolean, settings: UserSettings, permissionsOk: Boolean, installedVersion: String, update: UpdateState, actions: SettingsActions, mosqueGpsOk: Boolean = true) {
    val c = LocalAppColors.current
    var picker by remember { mutableStateOf<Picker?>(null) }

    val sounds = listOf("SILENT" to uiText(isBangla, "Silent", "সাইলেন্ট"), "VIBRATE" to uiText(isBangla, "Vibrate", "ভাইব্রেট"))
    val methods = listOf(
        "KARACHI" to uiText(isBangla, "Karachi", "করাচি"),
        "MUSLIM_WORLD_LEAGUE" to "Muslim World League",
        "EGYPTIAN" to uiText(isBangla, "Egyptian", "মিশরীয়"),
        "UMM_AL_QURA" to uiText(isBangla, "Umm al-Qura", "উম্মুল কুরা"),
        "MOON_SIGHTING_COMMITTEE" to "Moonsighting Committee",
        "NORTH_AMERICA" to uiText(isBangla, "North America", "উত্তর আমেরিকা")
    )
    val asr = listOf("HANAFI" to uiText(isBangla, "Hanafi", "হানাফি"), "STANDARD" to uiText(isBangla, "Standard", "অন্যান্য মাজহাব"))
    val latitudes = listOf(
        "MIDDLE_OF_THE_NIGHT" to uiText(isBangla, "Middle of the night", "মধ্যরাত"),
        "SEVENTH_OF_THE_NIGHT" to uiText(isBangla, "One-seventh of the night", "রাতের এক-সপ্তমাংশ"),
        "TWILIGHT_ANGLE" to uiText(isBangla, "Twilight angle", "গোধূলি কোণ")
    )
    // Shown as today's date, so the user only has to pick the right one.
    val hijri = (-2..2).map { it to hijriDate(LocalDate.now(), settings.moon.copy(adjustmentDays = it), isBangla) }
    val languages = listOf("bn" to "বাংলা", "en" to "English")

    PageColumn(bottom, 14.dp) {
        PageTitle(uiText(isBangla, "Settings", "সেটিংস"))
        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                AppLogo(52.dp)
                Column(Modifier.weight(1f)) {
                    TitleText(uiText(isBangla, "Prayer automation", "নামাজের অটোমেশন"), size = 19.sp)
                    Hint(
                        if (permissionsOk && !mosqueGpsOk) uiText(isBangla, "Mosque GPS needs attention: see Mosque", "মসজিদের GPS কাজ করছে না: মসজিদ পাতা দেখুন")
                        else if (permissionsOk) uiText(isBangla, "All permissions are fine", "সব অনুমতি ঠিক আছে")
                        else uiText(isBangla, "Setup is not finished", "সেটআপ শেষ হয়নি")
                    )
                }
                AppSwitch(settings.prayerAutomationEnabled, actions.setAutomation)
            }
        }

        // An update that is waiting comes first; otherwise it is at the end.
        val hasUpdate = update !in listOf(UpdateState.Idle, UpdateState.Checking, UpdateState.UpToDate)
        val updateCard = @Composable { UpdateCard(isBangla, installedVersion, update, actions.checkUpdate, actions.installUpdate) }
        if (hasUpdate) updateCard()

        Group(uiText(isBangla, "Sound", "সাউন্ড")) {
            ValueRow(R.drawable.ic_mute, uiText(isBangla, "How to go quiet", "নীরবের ধরন"), sounds.label(settings.defaultSoundProfile)) { picker = Picker.SOUND }
            HorizontalDivider(color = c.line)
            SwitchRow(R.drawable.ic_bell, uiText(isBangla, "Restore sound afterwards", "শেষে সাউন্ড ফেরানো"), settings.autoRestoreEnabled) {
                actions.setSound(settings.defaultSoundProfile, it)
            }
        }
        Group(uiText(isBangla, "Prepare for prayer", "নামাজের প্রস্তুতি")) {
            SwitchRow(R.drawable.ic_prayer, uiText(isBangla, "Tell me 15 minutes before", "জামাতের ১৫ মিনিট আগে জানান"), settings.remindersEnabled) {
                actions.setReminders(it, settings.remindersOff)
            }
            if (settings.remindersEnabled) {
                PrayerScheduleRepository.PRAYERS.chunked(3).forEach { row ->
                    Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { prayer ->
                            val on = prayer !in settings.remindersOff
                            PrayerChip(prayerLabel(prayer, isBangla), on, Modifier.weight(1f)) {
                                actions.setReminders(true, if (on) settings.remindersOff + prayer else settings.remindersOff - prayer)
                            }
                        }
                    }
                }
                Hint(
                    uiText(
                        isBangla,
                        "A notification without sound. A prayer that follows its Waqt, like Maghrib, is announced when its time begins.",
                        "শব্দ ছাড়া শুধু একটি নোটিফিকেশন। মাগরিবের মতো ওয়াক্ত ধরে চলা নামাজে ওয়াক্ত শুরু হলে আসবে।"
                    ),
                    Modifier.padding(bottom = 12.dp)
                )
            }
        }
        Group(uiText(isBangla, "Prayer times", "নামাজের সময়")) {
            ValueRow(
                R.drawable.ic_pin,
                uiText(isBangla, "Update location", "লোকেশন আপডেট"),
                if (settings.latitude != null) uiText(isBangla, "Set", "সেট করা আছে") else uiText(isBangla, "Not set", "দেওয়া হয়নি"),
                actions.refreshLocation
            )
            HorizontalDivider(color = c.line)
            ValueRow(R.drawable.ic_compass, uiText(isBangla, "Method", "হিসাবের পদ্ধতি"), methods.label(settings.calculationMethod)) { picker = Picker.METHOD }
            HorizontalDivider(color = c.line)
            ValueRow(R.drawable.ic_sun, uiText(isBangla, "Asr", "আসরের হিসাব"), asr.label(settings.asrMethod)) { picker = Picker.ASR }
            // Only matters where the night is very short; in Bangladesh it would be noise.
            if (settings.latitude != null && kotlin.math.abs(settings.latitude) > 45) {
                HorizontalDivider(color = c.line)
                ValueRow(R.drawable.ic_clock, uiText(isBangla, "High latitude", "উচ্চ অক্ষাংশ"), latitudes.label(settings.highLatitudeRule)) { picker = Picker.LATITUDE }
            }
            HorizontalDivider(color = c.line)
            ValueRow(R.drawable.ic_calendar, uiText(isBangla, "Hijri date", "হিজরি তারিখ"), hijri.label(settings.hijriAdjustmentDays)) { picker = Picker.HIJRI }
        }
        Group(uiText(isBangla, "Backup", "ব্যাকআপ")) {
            ValueRow(R.drawable.ic_save, uiText(isBangla, "Save a backup", "ব্যাকআপ রাখুন"), "", actions.saveBackup)
            HorizontalDivider(color = c.line)
            ValueRow(R.drawable.ic_restore, uiText(isBangla, "Restore a backup", "ব্যাকআপ ফেরান"), "", actions.restoreBackup)
        }
        Hint(
            uiText(
                isBangla,
                "The file holds your prayer times, settings and saved mosque locations. Keep it somewhere private, such as your own Google Drive.",
                "ফাইলে নামাজের সময়, সেটিংস আর সেভ করা মসজিদের লোকেশন থাকে। নিজের Google Drive-এর মতো ব্যক্তিগত জায়গায় রাখুন।"
            ),
            Modifier.padding(horizontal = 6.dp)
        )
        Group(uiText(isBangla, "App", "অ্যাপ")) {
            ValueRow(R.drawable.ic_language, uiText(isBangla, "Language", "ভাষা"), languages.label(settings.language)) { picker = Picker.LANGUAGE }
            HorizontalDivider(color = c.line)
            SwitchRow(R.drawable.ic_dark_mode, uiText(isBangla, "Dark mode", "ডার্ক মোড"), settings.isDarkTheme, actions.setDarkTheme)
            HorizontalDivider(color = c.line)
            ValueRow(R.drawable.ic_widget, uiText(isBangla, "Home screen widget", "হোম স্ক্রিনের উইজেট"), "", actions.addWidget)
            HorizontalDivider(color = c.line)
            ValueRow(R.drawable.ic_play, uiText(isBangla, "Setup and test", "সেটআপ ও পরীক্ষা"), "", actions.openSetup)
        }
        if (!hasUpdate) updateCard()
    }

    val close = uiText(isBangla, "Cancel", "বাতিল")
    val dismiss = { picker = null }
    when (picker) {
        Picker.SOUND -> ChoiceDialog(uiText(isBangla, "How to go quiet", "নীরবের ধরন"), sounds, settings.defaultSoundProfile, close, { actions.setSound(it, settings.autoRestoreEnabled) }, dismiss)
        Picker.METHOD -> ChoiceDialog(uiText(isBangla, "Method", "হিসাবের পদ্ধতি"), methods, settings.calculationMethod, close, { actions.setCalculation(it, settings.asrMethod) }, dismiss)
        Picker.ASR -> ChoiceDialog(uiText(isBangla, "Asr", "আসরের হিসাব"), asr, settings.asrMethod, close, { actions.setCalculation(settings.calculationMethod, it) }, dismiss)
        Picker.LATITUDE -> ChoiceDialog(uiText(isBangla, "High latitude", "উচ্চ অক্ষাংশ"), latitudes, settings.highLatitudeRule, close, actions.setHighLatitudeRule, dismiss)
        Picker.HIJRI -> ChoiceDialog(uiText(isBangla, "Hijri date today", "আজকের হিজরি তারিখ"), hijri, settings.hijriAdjustmentDays, close, actions.setHijriAdjustment, dismiss)
        Picker.LANGUAGE -> ChoiceDialog(uiText(isBangla, "Language", "ভাষা"), languages, settings.language, close, actions.setLanguage, dismiss)
        null -> Unit
    }
}

private fun <T> List<Pair<T, String>>.label(value: T): String = firstOrNull { it.first == value }?.second.orEmpty()

@Composable
private fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(title, Modifier.padding(start = 6.dp), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = LocalAppColors.current.goldText)
        AppCard(padding = PaddingValues(horizontal = 16.dp, vertical = 2.dp), content = content)
    }
}

@Composable
private fun PrayerChip(label: String, on: Boolean, modifier: Modifier, onChange: () -> Unit) {
    val c = LocalAppColors.current
    Surface(
        checked = on,
        onCheckedChange = { onChange() },
        modifier = modifier,
        shape = CircleShape,
        color = if (on) c.chosen else c.background,
        contentColor = if (on) c.onChosen else c.muted,
        border = BorderStroke(1.dp, if (on) c.chosen else c.line)
    ) {
        Box(Modifier.heightIn(min = 44.dp), contentAlignment = Alignment.Center) {
            Text(label, fontSize = 15.sp, maxLines = 1, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
        }
    }
}

@Composable
private fun ValueRow(icon: Int, title: String, value: String, onClick: () -> Unit) {
    val c = LocalAppColors.current
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        AppIcon(icon, c.icon, 23.dp)
        Text(title, Modifier.weight(1f), fontSize = 17.sp)
        Hint(value, Modifier.widthIn(max = 130.dp), align = TextAlign.End)
        AppIcon(R.drawable.ic_chevron_right, c.muted, 17.dp)
    }
}

@Composable
private fun SwitchRow(icon: Int, title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        AppIcon(icon, LocalAppColors.current.goldText, 23.dp)
        Text(title, Modifier.weight(1f), fontSize = 17.sp)
        AppSwitch(checked, onChange)
    }
}
