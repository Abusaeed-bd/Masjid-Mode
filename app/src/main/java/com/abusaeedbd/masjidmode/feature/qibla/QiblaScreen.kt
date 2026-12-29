package com.abusaeedbd.masjidmode.feature.qibla

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abusaeedbd.masjidmode.R
import com.abusaeedbd.masjidmode.domain.qibla.Qibla
import com.abusaeedbd.masjidmode.feature.setup.BackHeader
import com.abusaeedbd.masjidmode.ui.*
import com.abusaeedbd.masjidmode.ui.components.*
import com.abusaeedbd.masjidmode.ui.theme.LocalAppColors
import kotlin.math.abs
import kotlin.math.roundToInt

/** [bearing] is null until the location is known. */
@Composable
fun QiblaScreen(bottom: Dp, isBangla: Boolean, bearing: Float?, heading: Heading, onSetLocation: () -> Unit, onBack: () -> Unit) {
    val c = LocalAppColors.current
    PageColumn(bottom, band = 230.dp) {
        BackHeader(uiText(isBangla, "Qibla", "কিবলা"), isBangla, onBack)
        if (bearing == null) {
            AppCard {
                TitleText(uiText(isBangla, "Your location is needed", "আপনার লোকেশন দরকার"))
                Hint(uiText(isBangla, "The direction depends on where you are.", "কোথায় আছেন, তার ওপর কিবলার দিক নির্ভর করে।"))
                Spacer(Modifier.height(14.dp))
                PrimaryButton(uiText(isBangla, "Use current location", "বর্তমান লোকেশন নিন"), onSetLocation, icon = R.drawable.ic_pin)
            }
            return@PageColumn
        }

        val known = heading as? Heading.Known
        val turn = known?.let { Qibla.turn(it.degrees, bearing) }
        val fromNorth = minOf(bearing, 360 - bearing)
        val aligned = known != null && Qibla.isAligned(known.degrees, bearing)
        AppCard(padding = PaddingValues(18.dp)) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                TitleText(
                    when {
                        heading == Heading.Missing -> uiText(isBangla, "This phone has no compass", "এই ফোনে কম্পাস নেই")
                        turn == null -> uiText(isBangla, "Starting the compass…", "কম্পাস চালু হচ্ছে…")
                        aligned -> uiText(isBangla, "This is the Qibla", "এটাই কিবলা")
                        turn > 0 -> uiText(isBangla, "Turn right", "ডানে ঘুরুন")
                        else -> uiText(isBangla, "Turn left", "বামে ঘুরুন")
                    },
                    size = 27.sp,
                    color = if (aligned) c.goldText else c.title,
                    align = TextAlign.Center
                )
                Hint(
                    when {
                        heading == Heading.Missing -> uiText(
                            isBangla,
                            "Face north, then turn ${if (bearing > 180) "left" else "right"} ${degrees(fromNorth, false)}.",
                            "উত্তর দিকে মুখ করে ${if (bearing > 180) "বামে" else "ডানে"} ${degrees(fromNorth, true)} ঘুরলেই কিবলা।"
                        )
                        turn == null -> " "
                        aligned -> uiText(isBangla, "The top of your phone points at it", "ফোনের মাথা যেদিকে, কিবলা সেদিকে")
                        else -> uiText(isBangla, "${degrees(abs(turn), false)} more", "আর ${degrees(abs(turn), true)}")
                    },
                    align = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Dial(isBangla, known?.degrees ?: 0f, bearing, aligned)
                Spacer(Modifier.height(16.dp))
                Text(directionText(bearing, isBangla), fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                Hint(uiText(isBangla, "from your saved location", "আপনার সেভ করা লোকেশন থেকে"))
            }
        }

        if (known != null && !known.isReliable) {
            AppCard(color = c.goldSoft, border = BorderStroke(1.dp, c.gold)) {
                Text(uiText(isBangla, "The compass is not sure", "কম্পাস এখনো নিশ্চিত নয়"), fontWeight = FontWeight.SemiBold)
                Hint(
                    uiText(isBangla, "Move your phone in a figure of eight a few times.", "ফোনটা হাতে নিয়ে বাতাসে কয়েকবার ইংরেজি 8-এর মতো ঘোরান।"),
                    color = c.goldText
                )
            }
        }
        SecondaryButton(uiText(isBangla, "Travelling? Update location", "সফরে আছেন? লোকেশন আপডেট করুন"), onSetLocation, icon = R.drawable.ic_pin)
        Hint(
            uiText(
                isBangla,
                "Hold the phone flat, away from metal and magnets. A phone compass can be off by several degrees; in a mosque, follow the rows.",
                "ফোন সমান করে ধরুন, লোহা ও চুম্বক থেকে দূরে। ফোনের কম্পাস কয়েক ডিগ্রি ভুল হতে পারে। মসজিদে থাকলে কাতার দেখে দাঁড়ান।"
            ),
            Modifier.fillMaxWidth(),
            align = TextAlign.Center
        )
    }
}

/** The card turns with the phone; the arrow in the middle always points to the top of the screen. */
@Composable
private fun Dial(isBangla: Boolean, heading: Float, bearing: Float, aligned: Boolean) {
    val c = LocalAppColors.current
    // The words above already say what the picture shows.
    Box(Modifier.size(280.dp).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().rotate(-heading), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val ring = size.minDimension / 2 - 24.dp.toPx()
                drawCircle(c.greenSoft, ring)
                drawCircle(if (aligned) c.gold else c.border, ring, style = Stroke((if (aligned) 5 else 2).dp.toPx()))
                repeat(72) { step ->
                    val long = step % 18 == 0
                    rotate(step * 5f) {
                        drawLine(
                            if (long) c.icon else c.border,
                            Offset(center.x, center.y - ring + 7.dp.toPx()),
                            Offset(center.x, center.y - ring + (if (long) 17 else if (step % 6 == 0) 14 else 11).dp.toPx()),
                            strokeWidth = (if (long) 2.5f else 1.2f).dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
            listOf(
                0f to uiText(isBangla, "N", "উ"),
                90f to uiText(isBangla, "E", "পূ"),
                180f to uiText(isBangla, "S", "দ"),
                270f to uiText(isBangla, "W", "প")
            ).forEach { (angle, letter) ->
                OnRing(angle, 82.dp, heading) {
                    Text(letter, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = if (angle == 0f) c.goldText else c.muted)
                }
            }
            OnRing(bearing, 116.dp, heading) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape).background(if (aligned) c.gold else c.band).border(1.5.dp, c.gold, CircleShape),
                    contentAlignment = Alignment.Center
                ) { AppIcon(R.drawable.ic_kaaba, if (aligned) c.band else c.heroTime, 28.dp) }
            }
        }
        Canvas(Modifier.size(64.dp)) {
            val arrow = Path().apply {
                moveTo(center.x, 0f)
                lineTo(size.width * 0.84f, size.height * 0.92f)
                lineTo(center.x, size.height * 0.72f)
                lineTo(size.width * 0.16f, size.height * 0.92f)
                close()
            }
            drawPath(arrow, if (aligned) c.gold else c.accent)
        }
    }
}

/** Puts something on the turning card at [angle] and keeps it upright. */
@Composable
private fun BoxScope.OnRing(angle: Float, distance: Dp, heading: Float, content: @Composable () -> Unit) {
    val radians = Math.toRadians(angle.toDouble())
    Box(
        Modifier
            .align(Alignment.Center)
            .offset(distance * kotlin.math.sin(radians).toFloat(), distance * -kotlin.math.cos(radians).toFloat())
            .rotate(heading)
    ) { content() }
}

private fun degrees(value: Float, isBangla: Boolean) = value.roundToInt().localDigits(isBangla) + "°"

/** 278° west */
fun directionText(bearing: Float, isBangla: Boolean): String {
    val names = if (isBangla) listOf("উত্তর", "উত্তর-পূর্ব", "পূর্ব", "দক্ষিণ-পূর্ব", "দক্ষিণ", "দক্ষিণ-পশ্চিম", "পশ্চিম", "উত্তর-পশ্চিম")
    else listOf("north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west")
    return degrees(bearing, isBangla) + " " + names[(bearing / 45f).roundToInt() % 8]
}
