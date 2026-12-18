package com.abusaeedbd.masjidmode

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.abusaeedbd.masjidmode.ui.MasjidModeApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as MasjidModeApplication).container
        setContent {
            MasjidModeApp(container = container)
        }
    }
}
