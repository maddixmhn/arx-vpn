package app.msx.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

object MsxGradients {
    val connected: Brush
        get() = Brush.linearGradient(
            colors = listOf(MsxViolet, MsxHotPink, MsxAccent),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )

    private val sessionPalettes: List<List<Color>> = listOf(
        listOf(MsxViolet, MsxHotPink, MsxAccent),
        listOf(MsxDeepViolet, MsxViolet, MsxCyan),
        listOf(MsxHotPink, MsxViolet, MsxCyan),
        listOf(MsxViolet, MsxCyan, MsxAccent),
        listOf(MsxDeepViolet, MsxHotPink, MsxViolet),
    )

    fun forSession(sessionId: Int): Brush = Brush.linearGradient(
        colors = paletteFor(sessionId),
        start = Offset(0f, 0f),
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
    )

    private fun paletteFor(sessionId: Int): List<Color> =
        sessionPalettes[((sessionId % sessionPalettes.size) + sessionPalettes.size) % sessionPalettes.size]

    fun connectedStops(sessionId: Int): List<Color> =
        listOf(MsxDeepViolet) + paletteFor(sessionId)

    val connectingStops: List<Color> = listOf(MsxDeepViolet, MsxViolet, MsxHotPink)

    val idle: Brush
        get() = Brush.linearGradient(
            colors = listOf(MsxDeepViolet, MsxViolet, MsxHotPink.copy(alpha = 0.7f)),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )

    val connecting: Brush
        get() = Brush.linearGradient(
            colors = listOf(MsxViolet, MsxCyan, MsxAccent),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
}
