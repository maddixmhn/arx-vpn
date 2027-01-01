package app.msx.desktop

import app.msx.desktop.core.Os
import java.util.Locale

internal const val NATIVE_FRAME_FLAG = "--native-frame"

/** Unknown window systems retain the OS frame; a startup switch can restore it everywhere. */
internal fun useAppWindowChrome(os: Os, args: Array<String>): Boolean =
    os in setOf(Os.WINDOWS, Os.LINUX, Os.MACOS) && NATIVE_FRAME_FLAG !in args

internal enum class CaptionAction { Minimize, MaximizeRestore, Close }

internal fun captionActions(os: Os): List<CaptionAction> =
    if (os == Os.MACOS) listOf(CaptionAction.Close, CaptionAction.Minimize, CaptionAction.MaximizeRestore)
    else listOf(CaptionAction.Minimize, CaptionAction.MaximizeRestore, CaptionAction.Close)

/** Desktop-only accessibility names; keep Android's shared resource package untouched. */
internal data class CaptionLabels(val minimize: String, val maximize: String, val restore: String, val close: String)

internal fun captionLabels(languageTag: String): CaptionLabels =
    when (Locale.forLanguageTag(languageTag).language) {
        "fa" -> CaptionLabels("کمینه کردن", "بیشینه کردن", "بازگرداندن اندازه پنجره", "بستن")
        "es" -> CaptionLabels("Minimizar", "Maximizar", "Restaurar ventana", "Cerrar")
        "ru" -> CaptionLabels("Свернуть", "Развернуть", "Восстановить окно", "Закрыть")
        "zh" -> CaptionLabels("最小化", "最大化", "还原窗口", "关闭")
        else -> CaptionLabels("Minimize", "Maximize", "Restore window", "Close")
    }

/** Tracks global screen positions without consuming Compose's draggable-area events. */
internal class CaptionDoubleClick(
    private val slop: Double,
    private val minIntervalMs: Long,
    private val maxIntervalMs: Long,
) {
    private data class Press(val x: Int, val y: Int, val at: Long)
    private var down: Press? = null
    private var previousClick: Press? = null

    fun press(x: Int, y: Int, timeMs: Long) {
        down = Press(x, y, timeMs)
    }

    fun move(x: Int, y: Int) {
        if (down?.let { distance(it, x, y) > slop } == true) cancel()
    }

    /** A motion or long hold is never counted as a click. */
    fun release(x: Int, y: Int, timeMs: Long): Boolean {
        val start = down
        down = null
        if (start == null || timeMs - start.at !in 0..maxIntervalMs || distance(start, x, y) > slop) {
            previousClick = null
            return false
        }
        val previous = previousClick
        if (previous != null && start.at - previous.at in minIntervalMs..maxIntervalMs &&
            distance(previous, x, y) <= slop) {
            previousClick = null
            return true
        }
        previousClick = Press(x, y, timeMs)
        return false
    }

    fun cancel() {
        down = null
        previousClick = null
    }

    private fun distance(p: Press, x: Int, y: Int): Double =
        kotlin.math.hypot(x.toDouble() - p.x, y.toDouble() - p.y)
}
