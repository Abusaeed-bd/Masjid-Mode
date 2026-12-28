package com.abusaeedbd.masjidmode.feature.welcome

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.abusaeedbd.masjidmode.R
import com.abusaeedbd.masjidmode.ui.*
import com.abusaeedbd.masjidmode.ui.components.*
import com.abusaeedbd.masjidmode.ui.theme.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource

/** First launch only. Always light, because the artwork is a morning scene. */
@Composable
fun WelcomeScreen(isBangla: Boolean, onStart: () -> Unit, onSwitchLanguage: () -> Unit) {
    val c = LightAppColors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFFBF6EC), Color(0xFFF6E6CA), c.background)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(28.dp))
        AppLogo(88.dp)
        TitleText("Masjid Mode", Modifier.padding(top = 14.dp), 40.sp, c.title)
        TitleText(
            uiText(isBangla, "A quiet phone,\nan undisturbed prayer", "ফোন থাকুক নীরব,\nনামাজ হোক নির্বিঘ্ন"),
            size = 21.sp,
            color = Color(0xFF4A4636),
            align = TextAlign.Center
        )
        Image(
            painterResource(R.drawable.art_mosque_scene),
            contentDescription = null,
            // Takes whatever height is left and loses only sky, so both buttons always fit.
            contentScale = ContentScale.Crop,
            alignment = Alignment.BottomCenter,
            modifier = Modifier.fillMaxWidth().weight(1f)
        )
        Column(Modifier.padding(horizontal = 28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                uiText(
                    isBangla,
                    "At Jamaat time your phone goes quiet by itself, then its sound comes back.",
                    "জামাতের সময় হলে ফোন নিজে নীরব হবে, শেষে আগের সাউন্ড ফিরে আসবে।"
                ),
                color = Color(0xFF5C5848),
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            PrimaryButton(uiText(isBangla, "Get started", "শুরু করুন"), onStart, container = c.accent, content = c.onAccent)
            PrimaryButton(
                uiText(isBangla, "বাংলা", "English"),
                onSwitchLanguage,
                container = c.card,
                content = c.title,
                border = BorderStroke(1.dp, c.border)
            )
        }
    }
}
