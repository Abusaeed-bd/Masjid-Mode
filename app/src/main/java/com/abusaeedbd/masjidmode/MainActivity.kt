package com.abusaeedbd.masjidmode

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.abusaeedbd.masjidmode.ui.MasjidModeApp
import com.abusaeedbd.masjidmode.ui.theme.MasjidModeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MasjidModeTheme {
                MasjidModeApp()
            }
        }
    }
}
