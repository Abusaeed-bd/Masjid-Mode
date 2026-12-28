package com.abusaeedbd.masjidmode.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abusaeedbd.masjidmode.R
import com.abusaeedbd.masjidmode.ui.*
import com.abusaeedbd.masjidmode.ui.components.*
import com.abusaeedbd.masjidmode.ui.theme.LocalAppColors
import java.time.LocalDateTime
import kotlin.math.roundToInt

private const val SHORTEST = 5
private const val LONGEST = 180

/** Choose any length: drag for steps of five minutes, tap plus or minus for one. */
@Composable
internal fun QuietTimer(bottom: Dp, isBangla: Boolean, now: LocalDateTime, onStart: (Int) -> Unit) {
    val c = LocalAppColors.current
    var minutes by rememberSaveable { mutableIntStateOf(45) }
    val length = durationText(minutes, isBangla)
    val end = clock(now.plusMinutes(minutes.toLong()).toLocalTime(), isBangla)
    val view = remember { BringIntoViewRequester() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    // The navigation bar covers the end of the page, so scroll past it as well.
    val covered = with(LocalDensity.current) { (bottom + 36.dp).toPx() }
    LaunchedEffect(size != IntSize.Zero) {
        if (size != IntSize.Zero) view.bringIntoView(Rect(0f, 0f, size.width.toFloat(), size.height + covered))
    }

    Column(Modifier.fillMaxWidth().bringIntoViewRequester(view).onSizeChanged { size = it }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton(R.drawable.ic_minus, uiText(isBangla, "One minute less", "এক মিনিট কম"), minutes > SHORTEST) { minutes-- }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                TitleText(length, size = 28.sp, color = c.title, align = TextAlign.Center)
                Hint(uiText(isBangla, "Sound returns at $end", "${end}-এ সাউন্ড ফিরবে"), align = TextAlign.Center)
            }
            StepButton(R.drawable.ic_plus, uiText(isBangla, "One minute more", "এক মিনিট বেশি"), minutes < LONGEST) { minutes++ }
        }
        Slider(
            value = minutes.toFloat(),
            onValueChange = { minutes = ((it / 5).roundToInt() * 5).coerceIn(SHORTEST, LONGEST) },
            valueRange = SHORTEST.toFloat()..LONGEST.toFloat(),
            colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.goldSoft),
            modifier = Modifier.semantics {
                contentDescription = uiText(isBangla, "Quiet for", "কতক্ষণ নীরব")
                stateDescription = length
            }
        )
        Spacer(Modifier.height(4.dp))
        PrimaryButton(uiText(isBangla, "Start", "নীরব করুন"), { onStart(minutes) }, icon = R.drawable.ic_mute)
    }
}

@Composable
private fun StepButton(icon: Int, label: String, enabled: Boolean, onClick: () -> Unit) {
    val c = LocalAppColors.current
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = c.background,
        border = BorderStroke(1.dp, c.border)
    ) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            AppIcon(icon, if (enabled) c.title else c.muted, 22.dp, label)
        }
    }
}
