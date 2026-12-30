package com.abusaeedbd.masjidmode.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abusaeedbd.masjidmode.R
import com.abusaeedbd.masjidmode.ui.AppPage
import com.abusaeedbd.masjidmode.ui.theme.LocalAppColors
import com.abusaeedbd.masjidmode.ui.uiText

/** Floats above the page, which scrolls behind it. */
@Composable
fun BottomNavigation(page: AppPage, isBangla: Boolean, goTo: (AppPage) -> Unit) {
    val c = LocalAppColors.current
    Surface(
        modifier = Modifier.navigationBarsPadding().padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
        color = c.navigation,
        shape = RoundedCornerShape(30.dp),
        shadowElevation = 12.dp
    ) {
        Row(Modifier.padding(horizontal = 6.dp, vertical = 9.dp)) {
            listOf(
                Triple(AppPage.HOME, R.drawable.ic_home, uiText(isBangla, "Home", "হোম")),
                Triple(AppPage.PRAYER, R.drawable.ic_prayer, uiText(isBangla, "Prayer", "নামাজ")),
                Triple(AppPage.MOSQUES, R.drawable.ic_mosque, uiText(isBangla, "Mosque", "মসজিদ")),
                Triple(AppPage.HISTORY, R.drawable.ic_history, uiText(isBangla, "History", "ইতিহাস")),
                Triple(AppPage.SETTINGS, R.drawable.ic_settings, uiText(isBangla, "Settings", "সেটিংস"))
            ).forEach { (target, icon, label) ->
                val on = page == target || (target == AppPage.PRAYER && page in setOf(AppPage.EDITOR, AppPage.SHARE, AppPage.RECEIVED)) ||
                    (target == AppPage.HOME && page in setOf(AppPage.SETUP, AppPage.RAMADAN, AppPage.CALENDAR, AppPage.QIBLA))
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .selectable(selected = on, role = Role.Tab) { goTo(target) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        Modifier.width(52.dp).height(31.dp).clip(CircleShape).background(if (on) c.navigationOn else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) { AppIcon(icon, if (on) c.heroTime else c.navigationOff, 23.dp) }
                    Text(
                        label,
                        fontSize = 13.sp,
                        maxLines = 1,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (on) c.heroTime else c.navigationOff
                    )
                }
            }
        }
    }
}
