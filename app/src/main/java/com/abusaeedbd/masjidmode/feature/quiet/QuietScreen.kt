package com.abusaeedbd.masjidmode.feature.quiet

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
import androidx.compose.ui.graphics.drawscope.Stroke
import com.abusaeedbd.masjidmode.data.local.entity.AutomationSessionEntity
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.delay

@Composable
fun QuietScreen(isBangla: Boolean, session: AutomationSessionEntity, onRestore: () -> Unit) {
    val c = LocalAppColors.current
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(1_000)
        }
    }
    val left = (session.expiresAtEpochMillis - now).coerceAtLeast(0)
    val total = (session.expiresAtEpochMillis - session.startedAtEpochMillis).coerceAtLeast(1)
    val end = Instant.ofEpochMilli(session.expiresAtEpochMillis).atZone(ZoneId.systemDefault()).toLocalTime()

    Box(Modifier.fillMaxSize().background(c.hero).clipToBounds()) {
        Ornament(c.heroGold, 0.2f, 260.dp, Modifier.align(Alignment.TopStart), (-110).dp, (-90).dp)
        Ornament(c.heroGold, 0.2f, 300.dp, Modifier.align(Alignment.CenterEnd), 130.dp, (-40).dp)
        Skyline(c.heroShade, Modifier.fillMaxWidth().align(Alignment.BottomCenter), alpha = 0.6f)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 26.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(prayerLabel(session.sourceLabel, isBangla), color = c.heroMuted)
            TitleText(
                when {
                    session.userOverride -> uiText(isBangla, "You turned sound on", "আপনি সাউন্ড চালু করেছেন")
                    session.soundProfile == "VIBRATE" -> uiText(isBangla, "Your phone is on vibrate", "ফোন এখন ভাইব্রেটে")
                    else -> uiText(isBangla, "Your phone is quiet", "ফোন এখন নীরব")
                },
                size = 32.sp,
                color = c.onHero,
                align = TextAlign.Center
            )
            Spacer(Modifier.height(32.dp))
            Box(Modifier.size(264.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize().padding(8.dp)) {
                    val stroke = Stroke(10.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(c.heroDeep)
                    drawCircle(Color(0xFF3D6957), style = stroke)
                    drawArc(c.heroGold, -90f, 360f * left / total, useCenter = false, style = stroke)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AppIcon(R.drawable.ic_mute, c.heroGold, 30.dp)
                    val seconds = ((left + 999) / 1000).toInt()
                    val value = if (seconds > 60) (seconds + 59) / 60 else seconds
                    TitleText(value.localDigits(isBangla), size = 62.sp, color = c.onHero)
                    Text(
                        if (seconds > 60) uiText(isBangla, "minutes left", "মিনিট বাকি") else uiText(isBangla, "seconds left", "সেকেন্ড বাকি"),
                        color = c.heroMuted,
                        fontSize = 17.sp
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(
                uiText(isBangla, "Your sound comes back by itself\nat ${clock(end, false)}.", "${clock(end, true)}-এ আগের সাউন্ড\nনিজে থেকেই ফিরে আসবে।"),
                color = c.onHero,
                fontSize = 18.sp,
                lineHeight = 28.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(40.dp))
            PrimaryButton(
                uiText(isBangla, "Restore sound now", "এখনই সাউন্ড ফেরান"),
                onRestore,
                icon = R.drawable.ic_bell,
                container = c.onHero,
                content = c.hero
            )
        }
    }
}
