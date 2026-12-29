package com.abusaeedbd.masjidmode.feature.setup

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

data class SetupStep(
    val title: String,
    val detail: String,
    val done: Boolean,
    val action: String,
    val onClick: () -> Unit
)

/** One checklist that takes a new user from install to a working app, and later shows what broke. */
@Composable
fun SetupScreen(
    bottom: Dp,
    isBangla: Boolean,
    steps: List<SetupStep>,
    canTest: Boolean,
    onTest: () -> Unit,
    onRestoreBackup: () -> Unit,
    onBack: () -> Unit
) {
    val c = LocalAppColors.current
    val remaining = steps.count { !it.done }
    val current = steps.indexOfFirst { !it.done }
    PageColumn(bottom, band = 168.dp) {
        BackHeader(
            when (remaining) {
                0 -> uiText(isBangla, "Everything is ready", "সবকিছু প্রস্তুত")
                1 -> uiText(isBangla, "One step left", "আর একটি ধাপ বাকি")
                else -> uiText(isBangla, "$remaining steps left", "আর ${remaining.localDigits(true)}টি ধাপ বাকি")
            },
            isBangla,
            onBack
        )
        Text(
            if (remaining == 0) uiText(isBangla, "Your phone will go quiet by itself.", "নামাজের সময় ফোন নিজে থেকেই নীরব হবে।")
            else uiText(isBangla, "Then your phone goes quiet by itself.", "শেষ হলেই ফোন নিজে থেকে নীরব হবে।"),
            color = c.navigationOff
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            steps.indices.forEach { i ->
                Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(if (i < steps.size - remaining) c.heroGold else c.navigationOn))
            }
        }
        steps.forEachIndexed { index, step ->
            val isCurrent = index == current
            AppCard(
                padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                border = if (isCurrent) BorderStroke(2.dp, c.gold) else BorderStroke(1.dp, c.line),
                onClick = if (step.done) null else step.onClick
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (step.done) {
                        RoundIcon(R.drawable.ic_check, c.accent, c.onAccent)
                    } else {
                        Box(Modifier.size(38.dp).clip(CircleShape).background(c.goldSoft), contentAlignment = Alignment.Center) {
                            Text((index + 1).localDigits(isBangla), color = c.goldText, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(step.title, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                        Hint(step.detail)
                    }
                    if (!step.done) AppIcon(R.drawable.ic_chevron_right, c.icon, 20.dp)
                }
            }
        }
        steps.getOrNull(current)?.let { PrimaryButton(it.action, it.onClick) }
        SecondaryButton(
            uiText(isBangla, "Run a 1-minute test", "১ মিনিটের পরীক্ষা চালান"),
            onTest,
            icon = R.drawable.ic_play,
            enabled = canTest
        )
        Hint(
            uiText(
                isBangla,
                "Your phone goes quiet now and its sound returns after one minute.",
                "এখনই ফোন নীরব হবে, ১ মিনিট পর আগের সাউন্ড ফিরবে।"
            ),
            Modifier.fillMaxWidth(),
            align = TextAlign.Center
        )
        if (remaining > 0) {
            SecondaryButton(uiText(isBangla, "I have a backup", "আমার ব্যাকআপ আছে"), onRestoreBackup, icon = R.drawable.ic_restore)
        }
    }
}

@Composable
fun BackHeader(title: String, isBangla: Boolean, onBack: () -> Unit) {
    val c = LocalAppColors.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.offset(x = (-12).dp)) {
        IconButton(onClick = onBack) {
            AppIcon(R.drawable.ic_arrow_back, c.onHero, description = uiText(isBangla, "Back", "ফিরে যান"))
        }
        PageTitle(title)
    }
}
