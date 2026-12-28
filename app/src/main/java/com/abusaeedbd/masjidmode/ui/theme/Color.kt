package com.abusaeedbd.masjidmode.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Cream paper, forest green and quiet gold. Hero colours are the same in both themes. */
@Immutable
data class AppColors(
    val background: Color,
    val card: Color,
    val line: Color,
    val border: Color,
    val title: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val gold: Color,
    val goldText: Color,
    val goldSoft: Color,
    val greenSoft: Color,
    val switchOff: Color
) {
    val hero = Color(0xFF234B3C)
    val heroDeep = Color(0xFF1A3A2E)
    val heroShade = Color(0xFF36614F)
    val onHero = Color(0xFFFBF4E6)
    val heroMuted = Color(0xFFEBD5A6)
    val heroGold = Color(0xFFE3BC73)
}

val LightAppColors = AppColors(
    background = Color(0xFFF8F1E5),
    card = Color(0xFFFFFCF6),
    line = Color(0xFFEADFCB),
    border = Color(0xFFD8BC86),
    title = Color(0xFF234B3C),
    ink = Color(0xFF2A2E28),
    muted = Color(0xFF625E50),
    accent = Color(0xFF234B3C),
    onAccent = Color(0xFFFBF4E6),
    gold = Color(0xFFC4964A),
    goldText = Color(0xFF83601F),
    goldSoft = Color(0xFFF4E3C1),
    greenSoft = Color(0xFFE3EBDD),
    switchOff = Color(0xFFCFC5B0)
)

val DarkAppColors = AppColors(
    background = Color(0xFF10211A),
    card = Color(0xFF183026),
    line = Color(0xFF2B4A3D),
    border = Color(0xFF5E5535),
    title = Color(0xFFF3E6C8),
    ink = Color(0xFFF1EADB),
    muted = Color(0xFFB5B9A9),
    accent = Color(0xFFE3BC73),
    onAccent = Color(0xFF10211A),
    gold = Color(0xFFC4964A),
    goldText = Color(0xFFE3BC73),
    goldSoft = Color(0xFF3B3521),
    greenSoft = Color(0xFF24473A),
    switchOff = Color(0xFF4A5A50)
)

val LocalAppColors = staticCompositionLocalOf { LightAppColors }
