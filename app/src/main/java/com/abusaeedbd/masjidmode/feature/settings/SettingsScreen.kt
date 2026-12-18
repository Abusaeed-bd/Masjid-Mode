package com.abusaeedbd.masjidmode.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.abusaeedbd.masjidmode.ui.components.PageHeader
import com.abusaeedbd.masjidmode.ui.components.PreviewNotice
import com.abusaeedbd.masjidmode.ui.components.SettingGroupTitle
import com.abusaeedbd.masjidmode.ui.uiText

@Composable
fun SettingsScreen(
    contentPadding: PaddingValues,
    isBangla: Boolean,
    darkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    onLanguageChange: (Boolean) -> Unit,
    onOpenHealth: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader(
            uiText(isBangla, "Make it yours", "নিজের মতো সাজিয়ে নিন"),
            uiText(isBangla, "A calm experience, in your language and style.", "আপনার ভাষা ও পছন্দের সাজে একটি শান্ত অভিজ্ঞতা।")
        )

        SettingGroupTitle(uiText(isBangla, "PREFERENCES", "পছন্দসমূহ"))
        SettingsCard {
            SettingHeader(
                icon = Icons.Filled.Language,
                title = uiText(isBangla, "Language", "ভাষা"),
                subtitle = uiText(isBangla, "Choose your preferred language", "আপনার পছন্দের ভাষা বেছে নিন")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                FilterChip(
                    selected = !isBangla,
                    onClick = { onLanguageChange(false) },
                    label = { Text("English") }
                )
                FilterChip(
                    selected = isBangla,
                    onClick = { onLanguageChange(true) },
                    label = { Text("বাংলা") }
                )
            }
        }

        SettingsCard {
            SettingHeader(
                icon = Icons.Filled.DarkMode,
                title = uiText(isBangla, "Dark appearance", "ডার্ক মোড"),
                subtitle = uiText(isBangla, "Use a darker colour palette", "গাঢ় রঙের থিম ব্যবহার করুন")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    uiText(isBangla, if (darkTheme) "Dark theme is on" else "Light theme is on", if (darkTheme) "ডার্ক থিম চালু" else "লাইট থিম চালু"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Switch(checked = darkTheme, onCheckedChange = onDarkThemeChange)
            }
        }

        SettingGroupTitle(uiText(isBangla, "AUTOMATION", "অটোমেশন"))
        SettingsCard {
            SettingHeader(
                icon = Icons.Filled.Tune,
                title = uiText(isBangla, "Prayer and mosque rules", "নামাজ ও মসজিদের নিয়ম"),
                subtitle = uiText(isBangla, "Configure trigger, duration and sound profile in their feature screens.", "ট্রিগার, সময়কাল ও সাউন্ড প্রোফাইল সংশ্লিষ্ট স্ক্রিনে নির্ধারণ করুন।")
            )
            TextButton(onClick = onOpenHealth) {
                Text(uiText(isBangla, "Open automation health", "অটোমেশন অবস্থা দেখুন"))
            }
            Text(
                uiText(
                    isBangla,
                    "Automation switches will appear here after the engines and permission checks are implemented.",
                    "অটোমেশন ইঞ্জিন ও অনুমতি যাচাই তৈরি হলে এখানে চালু/বন্ধ করার সুইচ যোগ হবে।"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SettingGroupTitle(uiText(isBangla, "PRIVACY", "গোপনীয়তা"))
        SettingsCard {
            SettingHeader(
                icon = Icons.Filled.Security,
                title = uiText(isBangla, "Private by design", "গোপনীয়তাকে গুরুত্ব দিয়ে তৈরি"),
                subtitle = uiText(isBangla, "The MVP is planned to keep schedules and mosque data on your device.", "MVP-তে সময়সূচি ও মসজিদের তথ্য আপনার ডিভাইসেই রাখার পরিকল্পনা রয়েছে।")
            )
        }

        PreviewNotice(
            uiText(
                isBangla,
                "Language and theme changes work in this prototype. Other settings are design previews and are not connected to device automation.",
                "এই প্রোটোটাইপে ভাষা ও থিম পরিবর্তন কাজ করে। বাকি সেটিংস এখনো ডিভাইস অটোমেশনের সঙ্গে যুক্ত নয়।"
            )
        )
    }
}

@Composable
private fun SettingsCard(
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun SettingHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        androidx.compose.material3.Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
