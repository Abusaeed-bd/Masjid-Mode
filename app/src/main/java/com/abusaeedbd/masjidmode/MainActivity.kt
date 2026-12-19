package com.abusaeedbd.masjidmode

import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import com.abusaeedbd.masjidmode.ui.MasjidModeApp

class MainActivity : ComponentActivity() {
    private var nfcAdapter: NfcAdapter? = null
    @Volatile private var nfcTagListener: ((String) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        val container = (application as MasjidModeApplication).container
        setContent {
            MasjidModeApp(container = container)
        }
    }

    fun setNfcTagListener(listener: ((String) -> Unit)?) {
        nfcTagListener = listener
    }

    override fun onResume() {
        super.onResume()
        val adapter = nfcAdapter ?: return
        if (!adapter.isEnabled) return
        runCatching {
            adapter.enableReaderMode(
                this,
                { tag: Tag ->
                    val id = tag.id.joinToString(separator = "") { byte -> "%02X".format(byte.toInt() and 0xFF) }
                    runOnUiThread { nfcTagListener?.invoke(id) }
                },
                NfcAdapter.FLAG_READER_NFC_A or
                    NfcAdapter.FLAG_READER_NFC_B or
                    NfcAdapter.FLAG_READER_NFC_F or
                    NfcAdapter.FLAG_READER_NFC_V,
                null
            )
        }
    }

    override fun onPause() {
        runCatching { nfcAdapter?.disableReaderMode(this) }
        super.onPause()
    }
}
