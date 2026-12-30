package com.abusaeedbd.masjidmode.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abusaeedbd.masjidmode.R
import com.abusaeedbd.masjidmode.ui.theme.LocalAppColors
import com.abusaeedbd.masjidmode.ui.theme.TitleFont

/** The coloured inside of an icon. Icons that are not listed are plain lines. */
private val iconFills = mapOf(
    R.drawable.ic_share to R.drawable.ic_share_fill,
    R.drawable.ic_kaaba to R.drawable.ic_kaaba_fill,
    R.drawable.ic_widget to R.drawable.ic_widget_fill,
    R.drawable.ic_home to R.drawable.ic_home_fill,
    R.drawable.ic_prayer to R.drawable.ic_prayer_fill,
    R.drawable.ic_mosque to R.drawable.ic_mosque_fill,
    R.drawable.ic_history to R.drawable.ic_history_fill,
    R.drawable.ic_settings to R.drawable.ic_settings_fill,
    R.drawable.ic_clock to R.drawable.ic_clock_fill,
    R.drawable.ic_bell to R.drawable.ic_bell_fill,
    R.drawable.ic_mute to R.drawable.ic_mute_fill,
    R.drawable.ic_calendar to R.drawable.ic_calendar_fill,
    R.drawable.ic_dark_mode to R.drawable.ic_dark_mode_fill,
    R.drawable.ic_pin to R.drawable.ic_pin_fill,
    R.drawable.ic_language to R.drawable.ic_language_fill,
    R.drawable.ic_play to R.drawable.ic_play_fill,
    R.drawable.ic_save to R.drawable.ic_save_fill,
    R.drawable.ic_restore to R.drawable.ic_restore_fill,
    R.drawable.ic_qr to R.drawable.ic_qr_fill,
    R.drawable.ic_nfc to R.drawable.ic_nfc_fill,
    R.drawable.ic_vibrate to R.drawable.ic_vibrate_fill,
    R.drawable.ic_lantern to R.drawable.ic_lantern_fill,
    R.drawable.ic_quran to R.drawable.ic_quran_fill,
    R.drawable.ic_sun to R.drawable.ic_sun_fill,
    R.drawable.ic_compass to R.drawable.ic_compass_fill
)

/** Dark lines get a gold inside; light lines on green get a soft one of their own colour. */
@Composable
fun AppIcon(@DrawableRes id: Int, tint: Color, size: Dp = 24.dp, description: String? = null) {
    Box(Modifier.size(size)) {
        iconFills[id]?.let {
            val fill = if (tint.luminance() > 0.4f) tint.copy(alpha = 0.28f) else LocalAppColors.current.iconFill
            Icon(painterResource(it), contentDescription = null, tint = fill, modifier = Modifier.matchParentSize())
        }
        Icon(painterResource(id), contentDescription = description, tint = tint, modifier = Modifier.matchParentSize())
    }
}

@Composable
fun TitleText(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 20.sp,
    color: Color = LocalAppColors.current.ink,
    align: TextAlign? = null
) {
    Text(
        text,
        modifier = modifier,
        fontFamily = TitleFont,
        fontSize = size,
        lineHeight = size * 1.35f,
        color = color,
        textAlign = align
    )
}

@Composable
fun PageTitle(text: String, modifier: Modifier = Modifier) =
    TitleText(text, modifier, 28.sp, LocalAppColors.current.onHero)

@Composable
fun Hint(text: String, modifier: Modifier = Modifier, color: Color = LocalAppColors.current.muted, align: TextAlign? = null) {
    Text(text, modifier = modifier, fontSize = 14.sp, lineHeight = 20.sp, color = color, textAlign = align)
}

/** Keeps the area behind the status bar green while the page scrolls under it. */
@Composable
fun StatusStrip(scroll: ScrollState) {
    val moved by remember(scroll) { derivedStateOf { scroll.value > 0 } }
    if (!moved) return
    Box(Modifier.fillMaxWidth().background(LocalAppColors.current.band).windowInsetsTopHeight(WindowInsets.statusBars))
}

/**
 * Scrolling page body. The green [band] sits behind the title and the top of the first card;
 * [bottom] leaves room for the navigation bar.
 */
@Composable
fun PageColumn(bottom: Dp, spacing: Dp = 16.dp, band: Dp = 126.dp, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalAppColors.current
    Box(Modifier.fillMaxSize().background(c.background)) {
        val scroll = rememberScrollState()
        Box(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Box(Modifier.fillMaxWidth().clip(BandShape).background(c.band)) {
                Box(Modifier.matchParentSize()) {
                    Ornament(c.heroGold, 0.16f, 220.dp, Modifier.align(Alignment.TopEnd), 90.dp, (-70).dp)
                }
                Spacer(Modifier.statusBarsPadding().height(band))
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = bottom + 20.dp),
                verticalArrangement = Arrangement.spacedBy(spacing),
                content = content
            )
        }
        StatusStrip(scroll)
    }
}

val BandShape = RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp)

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(16.dp),
    color: Color = LocalAppColors.current.card,
    border: BorderStroke = BorderStroke(1.dp, LocalAppColors.current.line),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(26.dp)
    val c = LocalAppColors.current
    val card = modifier.fillMaxWidth().shadow(8.dp, shape, ambientColor = c.band.copy(alpha = 0.35f), spotColor = c.band.copy(alpha = 0.35f))
    val body = @Composable { Column(Modifier.fillMaxWidth().padding(padding), content = content) }
    if (onClick != null) {
        Surface(onClick = onClick, modifier = card, shape = shape, color = color, contentColor = c.ink, border = border, content = body)
    } else {
        Surface(modifier = card, shape = shape, color = color, contentColor = c.ink, border = border, content = body)
    }
}

/** An icon on its own soft tile. */
@Composable
fun IconTile(@DrawableRes id: Int, size: Dp = 44.dp) {
    val c = LocalAppColors.current
    Box(Modifier.size(size).clip(RoundedCornerShape(size * 0.34f)).background(c.greenSoft), contentAlignment = Alignment.Center) {
        AppIcon(id, c.icon, size * 0.58f)
    }
}

/** Deep green panel with the geometric ornament in its corner. */
@Composable
fun HeroPanel(
    modifier: Modifier = Modifier,
    color: Color = LocalAppColors.current.hero,
    ornament: Color = LocalAppColors.current.heroGold,
    skyline: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(color)) {
        Box(Modifier.matchParentSize()) {
            Ornament(ornament, 0.28f, 230.dp, Modifier.align(Alignment.TopEnd), shiftX = 84.dp, shiftY = (-84).dp)
            if (skyline) {
                Skyline(LocalAppColors.current.heroShade, Modifier.align(Alignment.BottomEnd).width(290.dp))
            }
        }
        content()
    }
}

@Composable
fun Ornament(color: Color, alpha: Float, size: Dp, modifier: Modifier = Modifier, shiftX: Dp = 0.dp, shiftY: Dp = 0.dp) {
    Image(
        painterResource(R.drawable.art_ornament),
        contentDescription = null,
        colorFilter = ColorFilter.tint(color),
        alpha = alpha,
        modifier = modifier.offset(shiftX, shiftY).requiredSize(size)
    )
}

@Composable
fun Skyline(color: Color, modifier: Modifier = Modifier, alpha: Float = 1f) {
    Image(
        painterResource(R.drawable.art_skyline),
        contentDescription = null,
        colorFilter = ColorFilter.tint(color),
        alpha = alpha,
        modifier = modifier.aspectRatio(390f / 150f)
    )
}

@Composable
fun AppLogo(size: Dp) {
    Image(
        painterResource(R.drawable.logo_mark),
        contentDescription = null,
        modifier = Modifier.size(size).clip(RoundedCornerShape(size * 0.29f)).background(LocalAppColors.current.hero)
    )
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    container: Color = LocalAppColors.current.accent,
    content: Color = LocalAppColors.current.onAccent,
    border: BorderStroke? = null,
    enabled: Boolean = true
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(50),
        color = if (enabled) container else container.copy(alpha = 0.45f),
        contentColor = content,
        border = border
    ) {
        Row(
            modifier = Modifier.heightIn(min = 56.dp).padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                AppIcon(icon, content, 22.dp)
                Spacer(Modifier.width(10.dp))
            }
            Text(text, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true
) {
    val c = LocalAppColors.current
    PrimaryButton(text, onClick, modifier, icon, c.card, c.title, BorderStroke(1.dp, c.border), enabled)
}

/** A round plus or minus button. */
@Composable
fun StepButton(@DrawableRes icon: Int, description: String, enabled: Boolean = true, onClick: () -> Unit) {
    val c = LocalAppColors.current
    Surface(onClick = onClick, enabled = enabled, shape = RoundedCornerShape(50), color = c.background, border = BorderStroke(1.dp, c.border)) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            AppIcon(icon, if (enabled) c.title else c.muted.copy(alpha = 0.5f), 22.dp, description)
        }
    }
}

/** A row of pills where exactly one is chosen. */
@Composable
fun <T> PillChoice(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    val c = LocalAppColors.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            val on = value == selected
            Surface(
                modifier = Modifier.weight(1f).selectable(selected = on, role = Role.RadioButton) { onSelect(value) },
                shape = RoundedCornerShape(50),
                color = if (on) c.accent else c.card,
                contentColor = if (on) c.onAccent else c.ink,
                border = BorderStroke(1.dp, if (on) c.accent else c.border)
            ) {
                Box(Modifier.heightIn(min = 48.dp).padding(horizontal = 6.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Text(
                        label,
                        fontSize = 16.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun AppSwitch(checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val c = LocalAppColors.current
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = c.onAccent,
            checkedTrackColor = c.accent,
            uncheckedThumbColor = c.card,
            uncheckedTrackColor = c.switchOff,
            uncheckedBorderColor = c.switchOff
        )
    )
}

@Composable
fun RoundIcon(@DrawableRes id: Int, background: Color, tint: Color, size: Dp = 38.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(50)).background(background),
        contentAlignment = Alignment.Center
    ) { AppIcon(id, tint, size * 0.52f) }
}

@Composable
fun <T> ChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    closeText: String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { TitleText(title, size = 22.sp) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().selectable(selected = value == selected, role = Role.RadioButton) {
                            onSelect(value)
                            onDismiss()
                        }.heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = value == selected, onClick = null)
                        Text(label, modifier = Modifier.padding(start = 12.dp), fontSize = 17.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(closeText) } }
    )
}
