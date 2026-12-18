package com.abusaeedbd.masjidmode.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.abusaeedbd.masjidmode.data.local.MasjidModeDatabase
import com.abusaeedbd.masjidmode.domain.model.Mosque
import com.abusaeedbd.masjidmode.feature.activity.ActivityScreen
import com.abusaeedbd.masjidmode.feature.active.ActiveSessionScreen
import com.abusaeedbd.masjidmode.feature.health.AutomationHealthScreen
import com.abusaeedbd.masjidmode.feature.home.HomeScreen
import com.abusaeedbd.masjidmode.feature.mosque.MosquesScreen
import com.abusaeedbd.masjidmode.feature.prayer.PrayerScreen
import com.abusaeedbd.masjidmode.feature.settings.SettingsScreen
import com.abusaeedbd.masjidmode.ui.theme.MasjidModeTheme
import com.abusaeedbd.masjidmode.ui.theme.GreenPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class TabItem(
    val page: AppPage,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasjidModeApp() {
    var page by rememberSaveable { mutableStateOf(AppPage.HOME) }
    var isBangla by rememberSaveable { mutableStateOf(false) }
    var darkTheme by rememberSaveable { mutableStateOf(false) }
    var schedules by remember { mutableStateOf(initialPrayerSchedules) }
    var mosques by remember { mutableStateOf(emptyList<MosqueUi>()) }
    val context = LocalContext.current
    LaunchedEffect(context) {
        mosques = withContext(Dispatchers.IO) {
            MasjidModeDatabase(context).getMosques().map { it.toUiModel() }
        }
    }

    val tabs = listOf(
        TabItem(AppPage.HOME, uiText(isBangla, "Home", "হোম"), Icons.Filled.Home),
        TabItem(AppPage.PRAYER, uiText(isBangla, "Prayer", "নামাজ"), Icons.Filled.AccessTime),
        TabItem(AppPage.MOSQUES, uiText(isBangla, "Mosques", "মসজিদ"), Icons.Filled.LocationOn),
        TabItem(AppPage.ACTIVITY, uiText(isBangla, "Activity", "ইতিহাস"), Icons.Filled.History),
        TabItem(AppPage.SETTINGS, uiText(isBangla, "Settings", "সেটিংস"), Icons.Filled.Settings)
    )
    val isMainPage = page in listOf(
        AppPage.HOME, AppPage.PRAYER, AppPage.MOSQUES, AppPage.ACTIVITY, AppPage.SETTINGS
    )
    val pageTitle = when (page) {
        AppPage.HOME -> "Masjid Mode"
        AppPage.PRAYER -> uiText(isBangla, "Prayer times", "নামাজের সময়")
        AppPage.MOSQUES -> uiText(isBangla, "My mosques", "আমার মসজিদ")
        AppPage.ACTIVITY -> uiText(isBangla, "Activity history", "কার্যক্রমের ইতিহাস")
        AppPage.SETTINGS -> uiText(isBangla, "Settings", "সেটিংস")
        AppPage.ACTIVE_SESSION -> uiText(isBangla, "Active session", "চলমান সেশন")
        AppPage.HEALTH -> uiText(isBangla, "Automation health", "অটোমেশন অবস্থা")
    }

    MasjidModeTheme(darkTheme = darkTheme) {
        Scaffold(
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        if (!isMainPage) {
                            IconButton(onClick = { page = AppPage.HOME }) {
                                Icon(
                                    imageVector = Icons.Filled.ArrowBack,
                                    contentDescription = uiText(isBangla, "Back", "ফিরে যান")
                                )
                            }
                        }
                    },
                    title = {
                        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                            Text(
                                pageTitle,
                                fontWeight = FontWeight.SemiBold,
                                style = androidx.compose.material3.MaterialTheme.typography.titleMedium
                            )
                            if (page == AppPage.HOME) {
                                Text(
                                    uiText(isBangla, "Your prayer companion", "আপনার নামাজের সঙ্গী"),
                                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { page = AppPage.HEALTH }) {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = uiText(isBangla, "Automation health", "অটোমেশন অবস্থা"),
                                tint = GreenPrimary
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (isMainPage) {
                    NavigationBar {
                        tabs.forEach { tab ->
                            NavigationBarItem(
                                selected = page == tab.page,
                                onClick = { page = tab.page },
                                icon = { Icon(tab.icon, contentDescription = null) },
                                label = { Text(tab.label) },
                                alwaysShowLabel = true
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            when (page) {
                AppPage.HOME -> HomeScreen(
                    contentPadding = innerPadding,
                    isBangla = isBangla,
                    mosqueCount = mosques.size,
                    onOpenPrayer = { page = AppPage.PRAYER },
                    onOpenMosques = { page = AppPage.MOSQUES },
                    onOpenSession = { page = AppPage.ACTIVE_SESSION },
                    onOpenHealth = { page = AppPage.HEALTH }
                )
                AppPage.PRAYER -> PrayerScreen(
                    contentPadding = innerPadding,
                    isBangla = isBangla,
                    schedules = schedules,
                    onUpdateSchedule = { updated ->
                        schedules = schedules.map { if (it.name == updated.name) updated else it }
                    }
                )
                AppPage.MOSQUES -> MosquesScreen(
                    contentPadding = innerPadding,
                    isBangla = isBangla,
                    mosques = mosques,
                    onMosquesChanged = { updated -> mosques = updated }
                )
                AppPage.ACTIVITY -> ActivityScreen(
                    contentPadding = innerPadding,
                    isBangla = isBangla
                )
                AppPage.SETTINGS -> SettingsScreen(
                    contentPadding = innerPadding,
                    isBangla = isBangla,
                    darkTheme = darkTheme,
                    onDarkThemeChange = { darkTheme = it },
                    onLanguageChange = { isBangla = it },
                    onOpenHealth = { page = AppPage.HEALTH }
                )
                AppPage.ACTIVE_SESSION -> ActiveSessionScreen(
                    contentPadding = innerPadding,
                    isBangla = isBangla,
                    onOpenPrayer = { page = AppPage.PRAYER },
                    onOpenMosques = { page = AppPage.MOSQUES }
                )
                AppPage.HEALTH -> AutomationHealthScreen(
                    contentPadding = innerPadding,
                    isBangla = isBangla
                )
            }
        }
    }
}


private fun Mosque.toUiModel(): MosqueUi = MosqueUi(
    id = id,
    name = name,
    address = address.orEmpty(),
    detectionMethod = preferredDetectionMethod,
    latitude = latitude,
    longitude = longitude,
    radiusMeters = radiusMeters,
    gpsEnabled = gpsEnabled,
    isInside = isInside,
    qrPayload = qrPayload,
    nfcTagId = nfcTagId
)
