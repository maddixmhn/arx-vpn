package app.msx.desktop

import app.msx.desktop.core.Os
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WindowChromePolicyTest {
    @Test
    fun supportedPlatformsHaveAppChromeButCanRestoreNativeFrame() {
        for (os in listOf(Os.WINDOWS, Os.LINUX, Os.MACOS)) {
            assertTrue(useAppWindowChrome(os, emptyArray()))
            assertFalse(useAppWindowChrome(os, arrayOf("--tray", "--native-frame")))
        }
        assertFalse(useAppWindowChrome(Os.OTHER, emptyArray()))
    }

    @Test
    fun captionOrderRespectsMacAndOtherDesktopConventions() {
        assertEquals(listOf(CaptionAction.Close, CaptionAction.Minimize, CaptionAction.MaximizeRestore), captionActions(Os.MACOS))
        for (os in listOf(Os.WINDOWS, Os.LINUX)) {
            assertEquals(listOf(CaptionAction.Minimize, CaptionAction.MaximizeRestore, CaptionAction.Close), captionActions(os))
        }
    }

    @Test
    fun captionNamesCoverAppLanguagesAndFallback() {
        assertEquals("بستن", captionLabels("fa-IR").close)
        assertEquals("Minimizar", captionLabels("es").minimize)
        assertEquals("Развернуть", captionLabels("ru").maximize)
        assertEquals("还原窗口", captionLabels("zh-CN").restore)
        assertEquals("Close", captionLabels("en-US").close)
        assertEquals(captionLabels("en"), captionLabels("de-DE"))
        for (tag in listOf("en", "fa", "es", "ru", "zh")) {
            val labels = captionLabels(tag)
            assertEquals(4, setOf(labels.minimize, labels.maximize, labels.restore, labels.close).size)
        }
    }

    private fun tracker() = CaptionDoubleClick(slop = 6.0, minIntervalMs = 40, maxIntervalMs = 300)
    private fun CaptionDoubleClick.click(x: Int, y: Int, at: Long): Boolean {
        press(x, y, at)
        return release(x, y, at + 10)
    }

    @Test
    fun doubleClickUsesScreenCoordinatesIncludingNegativeSecondaryMonitorCoordinates() {
        val c = tracker()
        assertFalse(c.click(-1400, 250, 100))
        assertTrue(c.click(-1398, 251, 200))
        assertFalse(c.click(-1398, 251, 260))
    }

    @Test
    fun draggingNeverTogglesMaximize() {
        val c = tracker()
        assertFalse(c.click(100, 100, 100))
        c.press(100, 100, 200)
        c.move(180, 180)
        assertFalse(c.release(100, 100, 210))
        assertFalse(c.click(100, 100, 260))
    }

    @Test
    fun distantSlowOrCancelledClicksNeverToggle() {
        val c = tracker()
        assertFalse(c.click(10, 10, 100))
        assertFalse(c.click(100, 100, 200))
        assertFalse(c.click(100, 100, 800))
        c.cancel()
        assertFalse(c.click(100, 100, 900))
        c.press(100, 100, 1000)
        assertFalse(c.release(100, 100, 1500))
    }
}
