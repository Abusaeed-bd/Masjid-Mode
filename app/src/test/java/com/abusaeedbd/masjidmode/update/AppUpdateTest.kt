package com.abusaeedbd.masjidmode.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppUpdateTest {
    private val base = "https://github.com/Abusaeed-bd/Masjid-Mode/releases/download/"

    private fun release(file: String, url: String = base + "x/" + file, draft: Boolean = false) =
        """{"name":"Masjid Mode 0.8.0","draft":$draft,"body":null,"assets":[
            {"name":"$file","browser_download_url":"$url","size":10,"digest":"sha256:${"a".repeat(64)}"}]}"""

    @Test
    fun picksTheHighestNewerBuild() {
        val update = AppUpdate.newest("[" + listOf(release("masjid-mode-9.apk"), release("masjid-mode-11.apk"), release("masjid-mode-10.apk")).joinToString() + "]", 9)!!
        assertEquals(11, update.versionCode)
        assertEquals("0.8.0", update.versionName)
        assertEquals("", update.notes)
        assertEquals("a".repeat(64), update.sha256)
    }

    @Test
    fun ignoresOldDraftAndForeignFiles() {
        val releases = listOf(
            release("masjid-mode-9.apk"),
            release("app-debug.apk"),
            release("masjid-mode-12.apk", draft = true),
            release("masjid-mode-13.apk", url = "https://example.com/masjid-mode-13.apk")
        )
        assertNull(AppUpdate.newest(releases.joinToString(",", "[", "]"), 9))
        assertNull(AppUpdate.newest("[]", 9))
    }
}
