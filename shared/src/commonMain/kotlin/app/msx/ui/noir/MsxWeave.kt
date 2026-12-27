package app.msx.ui.noir

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/**
 * The threads of the connect button as an ornament: they arrive loose and draw tight into the X of the mark.
 * [tight] false leaves them hanging, for screens where nothing is connected yet.
 */
@Composable
internal fun MsxWeave(
    thread: Color,
    accent: Color,
    modifier: Modifier = Modifier,
    tight: Boolean = true,
    animate: Boolean = true,
    threads: Int = 34,
) {
    val pull = remember { Animatable(if (animate && tight) 0f else if (tight) 1f else 0f) }
    LaunchedEffect(tight, animate) {
        val end = if (tight) 1f else 0f
        if (animate) pull.animateTo(end, tween(1500, delayMillis = 120, easing = FastOutSlowInEasing)) else pull.snapTo(end)
    }
    val drift = if (animate) {
        val loop = rememberInfiniteTransition(label = "msx-weave")
        val turn by loop.animateFloat(0f, 1f, infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Restart), label = "msx-weave-turn")
        turn
    } else {
        0.3f
    }
    Canvas(modifier.clipToBounds()) {
        val p = pull.value
        val middle = Offset(size.width / 2f, size.height / 2f)
        val path = Path()
        for (i in 0 until threads) {
            val t = i / (threads - 1f) * 2f - 1f
            val seed = (i * 0.618034f) % 1f
            val strong = i % 5 == 2
            val wave = sin((drift + seed) * 2f * PI.toFloat()) * 7.dp.toPx() * (1f - p * 0.8f)
            val from = middle.y + t * size.height * 0.52f
            val to = middle.y - t * size.height * 0.52f
            val knot = middle.y + t * 5.dp.toPx() * p + (from - middle.y) * 0.62f * (1f - p) + wave
            val sag = (1f - p) * (14f + 26f * seed).dp.toPx()
            val color = if (strong) accent else thread
            val alpha = if (strong) 0.45f + 0.55f * p else 0.28f + 0.2f * p
            val stroke = Stroke((if (strong) 2.2f else 1.2f).dp.toPx(), cap = StrokeCap.Round)
            val c1 = size.width * 0.24f
            val c2 = size.width * 0.32f
            path.reset()
            path.moveTo(-4f, from)
            path.cubicTo(c1, from + sag, c2, knot + sag, middle.x, knot)
            path.cubicTo(size.width - c2, knot + sag, size.width - c1, to + sag, size.width + 4f, to)
            drawPath(path, color, alpha, stroke)
            if (p > 0.9f && animate && i % 3 == 0) {
                val u = (drift + seed) % 1f
                val left = u < 0.5f
                val k = if (left) u * 2f else u * 2f - 1f
                val v = 1f - k
                val x0 = if (left) 0f else middle.x
                val x1 = if (left) c1 else size.width - c2
                val x2 = if (left) c2 else size.width - c1
                val x3 = if (left) middle.x else size.width
                val y0 = if (left) from else knot
                val y3 = if (left) knot else to
                val x = v * v * v * x0 + 3 * v * v * k * x1 + 3 * v * k * k * x2 + k * k * k * x3
                val y = v * v * v * y0 + 3 * v * v * k * y0 + 3 * v * k * k * y3 + k * k * k * y3
                drawCircle(accent, 2.4.dp.toPx(), Offset(x, y))
            }
        }
    }
}
