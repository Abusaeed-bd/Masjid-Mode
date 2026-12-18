package com.abusaeedbd.masjidmode.feature.health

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
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.abusaeedbd.masjidmode.ui.components.PageHeader
import com.abusaeedbd.masjidmode.ui.components.PreviewNotice
import com.abusaeedbd.masjidmode.ui.components.StatusPill
import com.abusaeedbd.masjidmode.ui.uiText

@Composable
fun AutomationHealthScreen(
    contentPadding: PaddingValues,
    isBangla: Boolean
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
            uiText(isBangla, "Automation health", "অটোমেশন অবস্থা"),
            uiText(isBangla, "Review what the app will need before automation can run.", "অটোমেশন চালুর আগে কোন অনুমতিগুলো লাগবে তা দেখুন।")
        )
        HealthItem(
            icon = Icons.Filled.AccessTime,
            title = uiText(isBangla, "Prayer schedule", "নামাজের সময়সূচি"),
            detail = uiText(isBangla, "Location and prayer calculation settings are not configured.", "অবস্থান ও নামাজের ক্যালকুলেশন সেটিংস নির্ধারণ করা হয়নি।"),
            state = uiText(isBangla, "Not set up", "সেটআপ হয়নি")
        )
        HealthItem(
            icon = Icons.Filled.LocationOn,
            title = uiText(isBangla, "Background location", "ব্যাকগ্রাউন্ড লোকেশন"),
            detail = uiText(isBangla, "Only needed if you enable GPS mosque detection.", "GPS দিয়ে মসজিদ শনাক্তকরণ চালু করলেই শুধু প্রয়োজন হবে।"),
            state = uiText(isBangla, "Not requested", "চাওয়া হয়নি")
        )
        HealthItem(
            icon = Icons.Filled.Notifications,
            title = uiText(isBangla, "Exact alarms and notifications", "নির্দিষ্ট সময়ের অ্যালার্ম ও নোটিফিকেশন"),
            detail = uiText(isBangla, "Required platform access will be checked during feature setup.", "ফিচার সেটআপের সময় প্রয়োজনীয় অনুমতি যাচাই করা হবে।"),
            state = uiText(isBangla, "Not checked", "যাচাই হয়নি")
        )
        HealthItem(
            icon = Icons.Filled.Security,
            title = uiText(isBangla, "Sound control", "সাউন্ড নিয়ন্ত্রণ"),
            detail = uiText(isBangla, "No sound profile has been applied. DND access is not requested.", "কোনো সাউন্ড প্রোফাইল প্রয়োগ করা হয়নি। DND অনুমতি চাওয়া হয়নি।"),
            state = uiText(isBangla, "Inactive", "নিষ্ক্রিয়")
        )
        PreviewNotice(
            uiText(
                isBangla,
                "These are planned setup checks, not live permission readings. This prototype has not requested location, notification, exact-alarm or DND access.",
                "এগুলো ভবিষ্যৎ সেটআপ যাচাইয়ের নমুনা, লাইভ অনুমতির অবস্থা নয়। এই প্রোটোটাইপ লোকেশন, নোটিফিকেশন, অ্যালার্ম বা DND অনুমতি চায়নি।"
            )
        )
    }
}

@Composable
private fun HealthItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    detail: String,
    state: String
) {
    Card(
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                StatusPill(state)
            }
        }
    }
}
