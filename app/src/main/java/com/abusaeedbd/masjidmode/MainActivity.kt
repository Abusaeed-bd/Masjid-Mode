package com.abusaeedbd.masjidmode

import android.content.Intent
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.abusaeedbd.masjidmode.ui.MasjidModeApp
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private var nfcAdapter: NfcAdapter? = null
    @Volatile private var nfcTagListener: ((String) -> Unit)? = null

    /** Text of a link that opened the app; cleared once it has been read. */
    val openedLink = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        // Reopening from the recent apps list repeats the old link.
        if (savedInstanceState == null && intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) openedLink.value = intent.dataString
        val container = (application as MasjidModeApplication).container
        setContent {
            MasjidModeApp(container = container)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.dataString?.let { openedLink.value = it }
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
