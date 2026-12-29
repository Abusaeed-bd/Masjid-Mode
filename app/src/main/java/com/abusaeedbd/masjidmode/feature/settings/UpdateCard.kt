package com.abusaeedbd.masjidmode.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abusaeedbd.masjidmode.R
import com.abusaeedbd.masjidmode.ui.*
import com.abusaeedbd.masjidmode.ui.components.*
import com.abusaeedbd.masjidmode.ui.theme.LocalAppColors
import com.abusaeedbd.masjidmode.update.AppUpdate
import com.abusaeedbd.masjidmode.update.UpdateProblem
import com.abusaeedbd.masjidmode.update.UpdateState

/** Shows the installed version, and leads through an update when there is one. */
@Composable
fun UpdateCard(isBangla: Boolean, installed: String, state: UpdateState, onCheck: () -> Unit, onInstall: (AppUpdate) -> Unit) {
    val c = LocalAppColors.current
    val update = when (state) {
        is UpdateState.Available -> state.update
        is UpdateState.Downloading -> state.update
        is UpdateState.Installing -> state.update
        is UpdateState.Failed -> state.update
        else -> null
    }
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
            IconTile(R.drawable.ic_save)
            Column(Modifier.weight(1f)) {
                TitleText(
                    if (update != null) uiText(isBangla, "Update available", "নতুন আপডেট এসেছে")
                    else uiText(isBangla, "App update", "অ্যাপ আপডেট"),
                    size = 19.sp
                )
                Hint(
                    if (update != null) uiText(isBangla, "$installed to ${update.versionName}", "${installed.localDigits(true)} থেকে ${update.versionName.localDigits(true)}")
                    else uiText(isBangla, "Version $installed", "সংস্করণ ${installed.localDigits(true)}")
                )
            }
        }
        if (update != null && update.notes.isNotBlank() && state !is UpdateState.Downloading) {
            Hint(update.notes, Modifier.padding(top = 12.dp), color = c.ink)
        }
        val message = when (state) {
            UpdateState.UpToDate -> uiText(isBangla, "You have the newest version.", "আপনার অ্যাপ একদম নতুন আছে।")
            is UpdateState.Installing -> uiText(isBangla, "Tap Update when Android asks.", "ফোন জিজ্ঞেস করলে Update চাপুন।")
            is UpdateState.Failed -> when (state.problem) {
                UpdateProblem.NETWORK -> uiText(isBangla, "Check your internet and try again.", "ইন্টারনেট দেখে আবার চেষ্টা করুন।")
                UpdateProblem.BUSY -> uiText(
                    isBangla,
                    "GitHub did not answer properly. Try again later, or turn the VPN off.",
                    "GitHub থেকে ঠিক উত্তর আসেনি। একটু পরে, অথবা VPN বন্ধ করে চেষ্টা করুন।"
                )
                UpdateProblem.BAD_FILE -> uiText(isBangla, "The download was damaged. Try again.", "ফাইলটি ঠিকমতো নামেনি। আবার চেষ্টা করুন।")
                UpdateProblem.OTHER_KEY -> uiText(
                    isBangla,
                    "This version has a different key. Save a backup, remove the app, then install the new one.",
                    "এই সংস্করণের চাবি আলাদা। আগে ব্যাকআপ রাখুন, তারপর অ্যাপ মুছে নতুনটা বসান।"
                )
                UpdateProblem.NOT_INSTALLED -> uiText(isBangla, "The update was not installed. Try again.", "আপডেট বসানো যায়নি। আবার চেষ্টা করুন।")
            }
            else -> null
        }
        val detail = (state as? UpdateState.Failed)?.detail?.let { " ($it)" }.orEmpty()
        if (message != null) Hint(message + detail, Modifier.padding(top = 12.dp), color = if (state is UpdateState.Failed) c.goldText else c.muted)
        Spacer(Modifier.height(14.dp))
        when {
            state is UpdateState.Downloading -> {
                Hint(uiText(isBangla, "Downloading: ${state.percent}%", "নামছে: ${state.percent.localDigits(true)}%"))
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(c.goldSoft)) {
                    Box(Modifier.fillMaxWidth(state.percent / 100f).fillMaxHeight().clip(CircleShape).background(c.accent))
                }
            }
            update != null -> PrimaryButton(
                if (state is UpdateState.Failed && state.problem == UpdateProblem.OTHER_KEY) uiText(isBangla, "Download the new APK", "নতুন APK নামান")
                else uiText(isBangla, "Update now", "এখনই আপডেট করুন"),
                { onInstall(update) },
                icon = R.drawable.ic_save, enabled = state !is UpdateState.Installing
            )
            else -> SecondaryButton(
                if (state == UpdateState.Checking) uiText(isBangla, "Checking…", "খোঁজা হচ্ছে…") else uiText(isBangla, "Check for an update", "আপডেট খুঁজুন"),
                onCheck, enabled = state != UpdateState.Checking
            )
        }
    }
}
