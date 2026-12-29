package com.abusaeedbd.masjidmode.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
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
    fun readsTheLatestFile() {
        fun file(code: Int, url: String = base + "preview-11/masjid-mode-$code.apk") =
            """{"versionCode":$code,"versionName":"0.8.0","notes":"• ঠিক হয়েছে\\n","url":"$url","size":10,"sha256":"${"b".repeat(64)}"}"""
        val update = AppUpdate.latest(file(10), 9)!!
        assertEquals("0.8.0", update.versionName)
        assertEquals("• ঠিক হয়েছে", update.notes)
        assertNull(AppUpdate.latest(file(9), 9))
        assertThrows(IllegalArgumentException::class.java) { AppUpdate.latest(file(10, "https://example.com/a.apk"), 9) }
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
