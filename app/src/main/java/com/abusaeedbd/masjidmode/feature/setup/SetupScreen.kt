package com.abusaeedbd.masjidmode.feature.setup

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.abusaeedbd.masjidmode.ui.components.PageHeader
import com.abusaeedbd.masjidmode.ui.uiText

data class SetupStep(
    val title: String,
    val detail: String,
    val done: Boolean,
    val action: String,
    val onClick: () -> Unit
)

/** One checklist that takes a new user from install to a working app, and later shows what broke. */
@Composable
fun SetupScreen(
    contentPadding: PaddingValues,
    isBangla: Boolean,
    steps: List<SetupStep>,
    canTest: Boolean,
    onTest: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(contentPadding)
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val remaining = steps.count { !it.done }
        PageHeader(
            uiText(isBangla, "Setup", "সেটআপ"),
            if (remaining == 0) uiText(isBangla, "Everything is ready.", "সবকিছু প্রস্তুত।")
            else uiText(isBangla, "$remaining steps left. Do them in order.", "আর $remaining টি ধাপ বাকি। একটির পর একটি করুন।")
        )
        steps.forEachIndexed { index, step ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            if (step.done) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                            contentDescription = if (step.done) uiText(isBangla, "Done", "সম্পন্ন") else uiText(isBangla, "Not done", "বাকি"),
                            tint = if (step.done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                        )
                        Text("${index + 1}. ${step.title}", fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        step.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!step.done) {
                        Button(onClick = step.onClick, modifier = Modifier.fillMaxWidth()) { Text(step.action) }
                    }
                }
            }
        }
        OutlinedButton(onClick = onTest, enabled = canTest, modifier = Modifier.fillMaxWidth()) {
            Text(uiText(isBangla, "Run a 1-minute test", "১ মিনিটের পরীক্ষা চালান"))
        }
        Text(
            uiText(
                isBangla,
                "Your phone goes quiet now and its sound returns after one minute. Lock the screen while you wait.",
                "এখনই ফোন নীরব হবে, ১ মিনিট পর আগের সাউন্ড ফিরবে। অপেক্ষার সময় স্ক্রিন বন্ধ রাখুন।"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
