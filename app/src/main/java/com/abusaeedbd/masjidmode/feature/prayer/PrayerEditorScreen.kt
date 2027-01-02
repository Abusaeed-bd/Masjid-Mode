package com.abusaeedbd.masjidmode.feature.prayer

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
import android.app.TimePickerDialog
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import com.abusaeedbd.masjidmode.feature.setup.BackHeader
import java.time.LocalTime

@Composable
fun PrayerEditorScreen(
    bottom: Dp,
    isBangla: Boolean,
    prayer: PrayerScheduleUi,
    onBack: () -> Unit,
    onSave: (PrayerScheduleUi) -> Unit
) {
    val c = LocalAppColors.current
    val context = LocalContext.current
    // Keyed by prayer only, so a background recalculation cannot wipe what is being edited.
    var draft by remember(prayer.key) { mutableStateOf(prayer) }
    var showError by remember(prayer.key) { mutableStateOf(false) }
    val time = if (draft.usesJamaat) draft.jamaat else draft.waqt

    val pickTime = {
        val start = time ?: draft.waqt ?: LocalTime.NOON
        TimePickerDialog(
            context,
            { _, hour, minute ->
                val picked = correctHalfOfDay(prayer.key, LocalTime.of(hour, minute))
                draft = if (draft.usesJamaat) draft.copy(jamaat = picked) else draft.copy(waqt = picked, waqtIsManual = true)
                showError = false
            },
            start.hour,
            start.minute,
            false
        ).show()
    }

    PageColumn(bottom, band = 76.dp) {
        BackHeader(prayerLabel(prayer.key, isBangla), isBangla, onBack)

        PillChoice(
            listOf(
                true to uiText(isBangla, "By Jamaat", "জামাত অনুযায়ী"),
                false to uiText(isBangla, "By Waqt", "ওয়াক্ত অনুযায়ী")
            ),
            draft.usesJamaat
        ) {
            draft = draft.copy(usesJamaat = it)
            showError = false
        }

        AppCard(
            border = if (showError) BorderStroke(2.dp, MaterialTheme.colorScheme.error) else BorderStroke(1.dp, c.line),
            onClick = pickTime
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (draft.usesJamaat) uiText(isBangla, "Jamaat time", "জামাতের সময়") else uiText(isBangla, "Waqt start", "ওয়াক্ত শুরু"),
                    fontSize = 15.sp,
                    color = c.muted
                )
                TitleText(time?.let { shortClock(it, isBangla) } ?: "– : –", size = 58.sp, color = c.title)
                if (time != null) Text(partOfDay(time, isBangla), fontWeight = FontWeight.SemiBold, color = c.goldText)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (time == null) uiText(isBangla, "Tap to set the time", "সময় দিতে চাপুন")
                    else uiText(isBangla, "Tap to change", "সময় বদলাতে চাপুন"),
                    color = c.title,
                    fontSize = 15.sp,
                    textDecoration = TextDecoration.Underline
                )
            }
        }
        if (showError) {
            Text(
                uiText(isBangla, "Set the time first.", "আগে সময় দিন।"),
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.SemiBold
            )
        }
        if (!draft.usesJamaat && draft.waqtIsManual) {
            SecondaryButton(
                uiText(isBangla, "Calculate it automatically", "নিজে থেকে হিসাব করুক"),
                { draft = draft.copy(waqtIsManual = false) }
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(uiText(isBangla, "When to start", "কখন নীরব হবে"), fontWeight = FontWeight.SemiBold)
                Hint(offsetText(draft.offsetMinutes, isBangla))
            }
            StepButton(R.drawable.ic_minus, uiText(isBangla, "Later", "পরে")) {
                draft = draft.copy(offsetMinutes = (draft.offsetMinutes - 5).coerceAtLeast(-120))
            }
            TitleText(
                kotlin.math.abs(draft.offsetMinutes).localDigits(isBangla),
                Modifier.width(56.dp),
                size = 22.sp,
                align = TextAlign.Center
            )
            StepButton(R.drawable.ic_plus, uiText(isBangla, "Earlier", "আগে")) {
                draft = draft.copy(offsetMinutes = (draft.offsetMinutes + 5).coerceAtMost(120))
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(uiText(isBangla, "Quiet for", "কতক্ষণ নীরব থাকবে"), fontWeight = FontWeight.SemiBold)
                Hint(durationText(draft.durationMinutes, isBangla))
            }
            StepButton(R.drawable.ic_minus, uiText(isBangla, "Shorter", "কম সময়")) {
                draft = draft.copy(durationMinutes = (draft.durationMinutes - 5).coerceAtLeast(10))
            }
            TitleText(
                draft.durationMinutes.localDigits(isBangla),
                Modifier.width(56.dp),
                size = 22.sp,
                align = TextAlign.Center
            )
            StepButton(R.drawable.ic_plus, uiText(isBangla, "Longer", "বেশি সময়")) {
                draft = draft.copy(durationMinutes = (draft.durationMinutes + 5).coerceAtMost(180))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(uiText(isBangla, "How", "কীভাবে নীরব হবে"), color = c.muted, fontSize = 15.sp)
            PillChoice(
                listOf("SILENT" to uiText(isBangla, "Silent", "সাইলেন্ট"), "VIBRATE" to uiText(isBangla, "Vibrate", "ভাইব্রেট")),
                draft.soundProfile
            ) { draft = draft.copy(soundProfile = it) }
        }

        val from = draft.copy(isEnabled = true).quietFrom
        if (from != null) {
            val until = from.plusMinutes(draft.durationMinutes.toLong())
            Surface(shape = RoundedCornerShape(18.dp), color = c.greenSoft, contentColor = c.ink) {
                Text(
                    if (prayer.key == "JUMUAH") {
                        uiText(isBangla, "Every Friday, quiet from ${clock(from, false)} to ${clock(until, false)}.", "প্রতি শুক্রবার ${clock(from, true)} থেকে ${clock(until, true)} পর্যন্ত ফোন নীরব থাকবে।")
                    } else {
                        uiText(isBangla, "Every day, quiet from ${clock(from, false)} to ${clock(until, false)}.", "প্রতিদিন ${clock(from, true)} থেকে ${clock(until, true)} পর্যন্ত ফোন নীরব থাকবে।")
                    },
                    Modifier.fillMaxWidth().padding(16.dp)
                )
            }
        }
        PrimaryButton(uiText(isBangla, "Save", "সংরক্ষণ করুন"), {
            // A blank Waqt is fine: it is calculated once the location is known.
            if (draft.usesJamaat && draft.jamaat == null) showError = true else onSave(draft.copy(isEnabled = true))
        })
    }
}

private fun offsetText(minutes: Int, isBangla: Boolean): String = when {
    minutes > 0 -> uiText(isBangla, "$minutes min before", "${minutes.localDigits(true)} মিনিট আগে")
    minutes < 0 -> uiText(isBangla, "${-minutes} min after", "${(-minutes).localDigits(true)} মিনিট পরে")
    else -> uiText(isBangla, "Exactly on time", "ঠিক সময়েই")
}
