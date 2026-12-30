package com.abusaeedbd.masjidmode.feature.share

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.abusaeedbd.masjidmode.R
import com.abusaeedbd.masjidmode.data.repository.PrayerScheduleRepository
import com.abusaeedbd.masjidmode.domain.share.SharedTimes
import com.abusaeedbd.masjidmode.feature.setup.BackHeader
import com.abusaeedbd.masjidmode.ui.*
import com.abusaeedbd.masjidmode.ui.components.*
import com.abusaeedbd.masjidmode.ui.theme.*
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** Send this mosque's times to others, or take the times someone else has sent. */
@Composable
fun ShareScreen(
    bottom: Dp,
    isBangla: Boolean,
    /** Empty when no Jamaat time has been set yet. */
    times: Map<String, LocalTime>,
    isRamadan: Boolean,
    today: LocalDate,
    mosqueNames: List<String>,
    onShare: (SharedTimes) -> Unit,
    onScan: () -> Unit,
    onPaste: () -> Unit,
    onBack: () -> Unit
) {
    val c = LocalAppColors.current
    var name by rememberSaveable { mutableStateOf(mosqueNames.firstOrNull().orEmpty().take(SharedTimes.MAX_NAME)) }
    val shared = SharedTimes(name, today, isRamadan, times)
    PageColumn(bottom) {
        BackHeader(uiText(isBangla, "Share times", "সময় শেয়ার"), isBangla, onBack)
        AppCard(padding = PaddingValues(18.dp)) {
            if (times.isEmpty()) {
                TitleText(uiText(isBangla, "No Jamaat times yet", "জামাতের সময় এখনো দেওয়া নেই"), size = 19.sp)
                Hint(uiText(isBangla, "Set them on the Prayer page first.", "আগে নামাজের পাতায় সময় দিন।"))
            } else {
                OutlinedTextField(
                    name, { name = it.take(SharedTimes.MAX_NAME) },
                    Modifier.fillMaxWidth(),
                    label = { Text(uiText(isBangla, "Mosque name", "মসজিদের নাম")) },
                    singleLine = true
                )
                if (mosqueNames.size > 1) {
                    Row(Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        mosqueNames.forEach { saved ->
                            val short = saved.take(SharedTimes.MAX_NAME)
                            Surface(onClick = { name = short }, shape = CircleShape, color = if (short == name) c.chosen else c.greenSoft, contentColor = if (short == name) c.onChosen else c.title) {
                                Box(Modifier.heightIn(min = 44.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) { Text(short, fontSize = 15.sp, maxLines = 1) }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                if (isRamadan) Hint(uiText(isBangla, "Times for Ramadan", "রমজানের সময়"), color = c.goldText)
                times.entries.sortedBy { PrayerScheduleRepository.PRAYERS.indexOf(it.key) }.forEach { (prayer, time) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text(prayerLabel(prayer, isBangla), Modifier.weight(1f), fontSize = 17.sp)
                        TitleText(clock(time, isBangla), size = 18.sp)
                    }
                }
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    uiText(isBangla, "Share the link", "লিংক শেয়ার করুন"),
                    { onShare(shared) }, icon = R.drawable.ic_share, enabled = name.isNotBlank()
                )
                val qr = remember(shared) { if (name.isBlank()) null else createQrBitmap(shared.toLink(), 640) }
                if (qr != null) {
                    Column(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Image(qr.asImageBitmap(), uiText(isBangla, "QR code with these times", "এই সময়গুলোর QR কোড"), Modifier.size(210.dp).clip(RoundedCornerShape(16.dp)))
                        Hint(uiText(isBangla, "Or let someone beside you scan this", "অথবা পাশের জনকে এটা স্ক্যান করতে দিন"), align = TextAlign.Center)
                    }
                }
            }
        }
        AppCard {
            TitleText(uiText(isBangla, "Got times from someone?", "কেউ সময় পাঠিয়েছেন?"), size = 19.sp)
            Hint(uiText(isBangla, "Tap the link in the message. If the app does not open, copy the message and paste it here.", "মেসেজের লিংকে চাপুন। অ্যাপ না খুললে মেসেজটা কপি করে এখানে পেস্ট করুন।"))
            Spacer(Modifier.height(12.dp))
            SecondaryButton(uiText(isBangla, "Paste the link", "লিংক পেস্ট করুন"), onPaste, icon = R.drawable.ic_restore)
            Spacer(Modifier.height(10.dp))
            SecondaryButton(uiText(isBangla, "Scan a QR code", "QR স্ক্যান করুন"), onScan, icon = R.drawable.ic_qr)
        }
    }
}

/** Nothing changes until the user has compared the times and agreed. */
@Composable
fun ReceivedTimesScreen(
    bottom: Dp,
    isBangla: Boolean,
    shared: SharedTimes,
    /** The Jamaat times now in use. */
    current: Map<String, LocalTime>,
    today: LocalDate,
    onApply: () -> Unit,
    onBack: () -> Unit
) {
    val c = LocalAppColors.current
    val changed = shared.times.filter { (prayer, time) -> current[prayer] != time }
    PageColumn(bottom) {
        BackHeader(uiText(isBangla, "New times", "নতুন সময়"), isBangla, onBack)
        AppCard(padding = PaddingValues(18.dp)) {
            TitleText(shared.mosque.ifEmpty { uiText(isBangla, "Mosque without a name", "নাম ছাড়া মসজিদ") }, size = 23.sp)
            Hint(
                uiText(isBangla, "Sent on ${shortDate(shared.date, false)}", "${shortDate(shared.date, true)} পাঠানো") +
                    if (shared.isRamadan) uiText(isBangla, " · for Ramadan", " · রমজানের জন্য") else ""
            )
            Spacer(Modifier.height(10.dp))
            shared.times.entries.sortedBy { PrayerScheduleRepository.PRAYERS.indexOf(it.key) }.forEachIndexed { index, (prayer, time) ->
                if (index > 0) HorizontalDivider(color = c.line)
                val isNew = prayer in changed
                Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(prayerLabel(prayer, isBangla), fontSize = 17.sp, fontWeight = if (isNew) FontWeight.SemiBold else FontWeight.Normal)
                        val old = current[prayer]?.let { shortClock(it, isBangla) }
                        Hint(
                            when {
                                !isNew -> uiText(isBangla, "Same as yours", "আগের মতোই")
                                old == null -> uiText(isBangla, "Yours is not set", "আপনার দেওয়া নেই")
                                else -> uiText(isBangla, "Yours: $old", "আপনার: $old")
                            }
                        )
                    }
                    TitleText(clock(time, isBangla), size = 20.sp, color = if (isNew) c.goldText else c.muted)
                }
            }
        }
        if (ChronoUnit.DAYS.between(shared.date, today) > OLD_DAYS) {
            AppCard(color = c.goldSoft, border = BorderStroke(1.dp, c.gold)) {
                Text(uiText(isBangla, "This link is old", "লিংকটা পুরোনো"), fontWeight = FontWeight.SemiBold)
                Hint(uiText(isBangla, "The mosque may have changed its times since then.", "এর মধ্যে মসজিদের সময় বদলে থাকতে পারে।"), color = c.goldText)
            }
        }
        if (changed.isEmpty()) {
            PrimaryButton(uiText(isBangla, "All the same, go back", "সব একই আছে, ফিরে যান"), onBack)
        } else {
            PrimaryButton(uiText(isBangla, "Use these times", "এই সময়গুলো বসান"), onApply, icon = R.drawable.ic_check)
            SecondaryButton(uiText(isBangla, "Keep mine", "আমারটাই থাক"), onBack)
        }
        Hint(
            uiText(
                isBangla,
                "Use these only if you pray at this mosque. Anyone can make such a link.",
                "এই মসজিদে নামাজ পড়লে তবেই বসান। এমন লিংক যে কেউ বানাতে পারে।"
            ),
            Modifier.fillMaxWidth(),
            align = TextAlign.Center
        )
    }
}

private const val OLD_DAYS = 21
