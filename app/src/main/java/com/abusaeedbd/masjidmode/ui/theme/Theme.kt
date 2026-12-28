package com.abusaeedbd.masjidmode.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.abusaeedbd.masjidmode.R

/** Headings and times. */
val TitleFont = FontFamily(Font(R.font.tiro_bangla))

val BodyFont = FontFamily(
    Font(R.font.hind_siliguri, FontWeight.Normal),
    Font(R.font.hind_siliguri_medium, FontWeight.Medium),
    Font(R.font.hind_siliguri_semibold, FontWeight.SemiBold)
)

private val AppTypography = Typography().run {
    fun TextStyle.body() = copy(fontFamily = BodyFont, letterSpacing = 0.sp)
    fun TextStyle.title() = copy(fontFamily = TitleFont, fontWeight = FontWeight.Normal, letterSpacing = 0.sp)
    copy(
        headlineSmall = headlineSmall.title(),
        titleLarge = titleLarge.title(),
        titleMedium = titleMedium.title(),
        titleSmall = titleSmall.body(),
        bodyLarge = bodyLarge.body(),
        bodyMedium = bodyMedium.body(),
        bodySmall = bodySmall.body(),
        labelLarge = labelLarge.body(),
        labelMedium = labelMedium.body(),
        labelSmall = labelSmall.body()
    )
}

@Composable
fun MasjidModeTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val c = if (darkTheme) DarkAppColors else LightAppColors
    // Material components (dialogs, text fields, snackbars) follow the same palette.
    val scheme = (if (darkTheme) darkColorScheme() else lightColorScheme()).copy(
        primary = c.accent,
        onPrimary = c.onAccent,
        primaryContainer = c.greenSoft,
        onPrimaryContainer = c.ink,
        secondary = c.gold,
        onSecondary = Color.White,
        secondaryContainer = c.greenSoft,
        onSecondaryContainer = c.ink,
        background = c.background,
        onBackground = c.ink,
        surface = c.card,
        onSurface = c.ink,
        surfaceVariant = c.goldSoft,
        onSurfaceVariant = c.muted,
        surfaceContainerLow = c.card,
        surfaceContainer = c.card,
        surfaceContainerHigh = c.card,
        surfaceContainerHighest = c.goldSoft,
        inverseSurface = c.hero,
        inverseOnSurface = c.onHero,
        outline = c.border,
        outlineVariant = c.line
    )
    MaterialTheme(colorScheme = scheme, typography = AppTypography) {
        CompositionLocalProvider(LocalAppColors provides c, LocalContentColor provides c.ink, content = content)
    }
}
