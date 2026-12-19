package com.abusaeedbd.masjidmode

import android.app.Application
import com.abusaeedbd.masjidmode.data.AppContainer

class MasjidModeApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
