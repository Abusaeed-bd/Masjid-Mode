package com.abusaeedbd.masjidmode.feature.activity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.abusaeedbd.masjidmode.ui.components.PageHeader
import com.abusaeedbd.masjidmode.ui.components.PreviewNotice
import com.abusaeedbd.masjidmode.ui.uiText

@Composable
fun ActivityScreen(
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
            uiText(isBangla, "Activity history", "কার্যক্রমের ইতিহাস"),
            uiText(isBangla, "A clear record of when a quiet session starts and ends.", "নীরব সেশন কখন শুরু ও শেষ হয় তার পরিষ্কার রেকর্ড।")
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    uiText(isBangla, "Nothing here yet", "এখনো কোনো কার্যক্রম নেই"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    uiText(
                        isBangla,
                        "When prayer or mosque automation is implemented, activation and restoration events will appear here.",
                        "নামাজ বা মসজিদ অটোমেশন চালু হলে এখানে সেশন শুরু ও সাউন্ড ফেরানোর তথ্য দেখা যাবে।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        PreviewNotice(
            uiText(
                isBangla,
                "No activity is recorded by this UI prototype. It does not monitor your location or change your sound mode.",
                "এই UI প্রোটোটাইপ কোনো কার্যক্রম রেকর্ড করে না। এটি আপনার অবস্থান পর্যবেক্ষণ করে না বা সাউন্ড মোড পরিবর্তন করে না।"
            )
        )
    }
}
