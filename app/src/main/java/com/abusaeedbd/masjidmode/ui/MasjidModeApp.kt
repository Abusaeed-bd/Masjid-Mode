package com.abusaeedbd.masjidmode.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import com.abusaeedbd.masjidmode.feature.history.HistoryScreen
import com.abusaeedbd.masjidmode.feature.home.HomeScreen
import com.abusaeedbd.masjidmode.feature.mosque.MosquesScreen
import com.abusaeedbd.masjidmode.feature.prayer.PrayerScreen
import com.abusaeedbd.masjidmode.feature.settings.SettingsScreen

private data class AppDestination(
    val label: String,
    val icon: ImageVector
)

private val destinations = listOf(
    AppDestination("Home", Icons.Filled.Home),
    AppDestination("Prayer", Icons.Filled.AccessTime),
    AppDestination("Mosques", Icons.Filled.LocationOn),
    AppDestination("History", Icons.Filled.History),
    AppDestination("Settings", Icons.Filled.Settings)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasjidModeApp() {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Masjid Mode") })
        },
        bottomBar = {
            NavigationBar {
                destinations.forEachIndexed { index, destination ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(destination.icon, contentDescription = destination.label) },
                        label = { Text(destination.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            0 -> HomeScreen(
                contentPadding = innerPadding,
                onOpenPrayer = { selectedTab = 1 }
            )
            1 -> PrayerScreen(contentPadding = innerPadding)
            2 -> MosquesScreen(contentPadding = innerPadding)
            3 -> HistoryScreen(contentPadding = innerPadding)
            else -> SettingsScreen(contentPadding = innerPadding)
        }
    }
}
