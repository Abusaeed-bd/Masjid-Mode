package com.abusaeedbd.masjidmode.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Deep green above and below, white cards between, and quiet gold. */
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
    val switchOff: Color,
    /** The top of every page and the area behind the status bar. */
    val band: Color,
    val hero: Color,
    val heroShade: Color,
    val navigation: Color,
    val navigationOn: Color,
    /** The next prayer and other chosen items inside cards. */
    val chosen: Color,
    val onChosen: Color,
    val onChosenStrong: Color,
    /** Icons are a line with a second colour inside. */
    val icon: Color,
    val iconFill: Color
) {
    val heroDeep = Color(0xFF1A3A2E)
    val onHero = Color(0xFFFBF4E6)
    val heroMuted = Color(0xFFEBD5A6)
    val heroGold = Color(0xFFE3BC73)
    val heroTime = Color(0xFFF3D699)
    val navigationOff = Color(0xFFAFC2B6)
}

val LightAppColors = AppColors(
    background = Color(0xFFF6F1E7),
    card = Color(0xFFFFFFFF),
    line = Color(0xFFEDE5D5),
    border = Color(0xFFD9C08A),
    title = Color(0xFF1B4333),
    ink = Color(0xFF222823),
    muted = Color(0xFF5A5D51),
    accent = Color(0xFF1B4333),
    onAccent = Color(0xFFFBF4E6),
    gold = Color(0xFFC4964A),
    goldText = Color(0xFF7D5A1A),
    goldSoft = Color(0xFFFAEBC8),
    greenSoft = Color(0xFFE3EDE6),
    switchOff = Color(0xFFCBC7BA),
    band = Color(0xFF173A2D),
    hero = Color(0xFF2B5C4A),
    heroShade = Color(0xFF3F7260),
    navigation = Color(0xFF173A2D),
    navigationOn = Color(0xFF2F6350),
    chosen = Color(0xFF1B4333),
    onChosen = Color(0xFFF3D699),
    onChosenStrong = Color(0xFFFFFFFF),
    icon = Color(0xFF1B4333),
    iconFill = Color(0xFFF0C96F)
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
    switchOff = Color(0xFF4A5A50),
    band = Color(0xFF183429),
    hero = Color(0xFF234B3C),
    heroShade = Color(0xFF36614F),
    navigation = Color(0xFF1C392E),
    navigationOn = Color(0xFF2F5A49),
    chosen = Color(0xFF3B3521),
    onChosen = Color(0xFFE3BC73),
    onChosenStrong = Color(0xFFF1EADB),
    icon = Color(0xFFE3BC73),
    iconFill = Color(0x59FFFFFF)
)

val LocalAppColors = staticCompositionLocalOf { LightAppColors }
