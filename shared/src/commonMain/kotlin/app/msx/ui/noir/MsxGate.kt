package app.msx.ui.noir

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.msx.domain.model.ConnectionState
import app.msx.shared.resources.Res
import app.msx.shared.resources.action_cancel
import app.msx.shared.resources.action_connect
import app.msx.shared.resources.action_disconnect
import app.msx.shared.resources.action_retry
import app.msx.shared.resources.home_download
import app.msx.shared.resources.home_upload
import app.msx.ui.glass.GlassIcons
import org.jetbrains.compose.resources.stringResource
import kotlin.math.ln

private const val Threads = 28
private val Eye = 132.dp
private val Bleed = 16.dp

private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

private fun curve(a: Float, b: Float, c: Float, d: Float, t: Float): Float {
    val u = 1f - t
    return u * u * u * a + 3f * u * u * t * b + 3f * u * t * t * c + t * t * t * d
}

/**
 * The home screen's one idea: a wall with a single tiny hole. Loose threads hang in front of it; connecting pulls
 * them tight, through the hole and out the other side, where they cross into an X. The hole is the button.
 */
@Composable
internal fun MsxGate(
    state: ConnectionState,
    statusTitle: String,
    elapsedSeconds: Int,
    animate: Boolean,
    height: Dp,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    val c = Noir.colors
    val motion = Noir.motion
    val haptics = rememberNoirHaptics()
    val live = state == ConnectionState.Connected
    val busy = state == ConnectionState.Connecting || state == ConnectionState.Reconnecting
    val locked = state == ConnectionState.Disconnecting
    val failed = state == ConnectionState.Error
    val pull by animateFloatAsState(
        when {
            live -> 1f
            busy -> 0.42f
            else -> 0f
        },
        motion.spring(0.62f, 60f),
        label = "msx-pull",
    )
    var clock by remember { mutableFloatStateOf(0f) }
    val moving = animate && motion.animate && (live || busy)
    LaunchedEffect(moving) {
        if (!moving) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) clock = (clock + (now - last) / 1_000_000_000f * 0.32f) % 1000f
                last = now
            }
        }
    }
    Box(modifier.fillMaxWidth().height(height), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val out = Bleed.toPx()
            val x0 = -out
            val x1 = size.width + out
            val cx = size.width / 2f
            val cy = size.height / 2f
            val ring = Eye.toPx() / 2f
            val wall = lerp(c.line2, c.line, pull.coerceIn(0f, 1f))
            val wallWidth = 2.dp.toPx()
            drawLine(wall, Offset(cx, 0f), Offset(cx, cy - ring - 10.dp.toPx()), wallWidth, StrokeCap.Round)
            drawLine(wall, Offset(cx, cy + ring + 10.dp.toPx()), Offset(cx, size.height), wallWidth, StrokeCap.Round)
            val path = Path()
            val through = ((pull - 0.45f) / 0.55f).coerceIn(0f, 1.05f)
            for (i in 0 until Threads) {
                val t = i / (Threads - 1f) * 2f - 1f
                val seed = (i * 0.618034f) % 1f
                val strong = i % 5 == 2
                val yLeft = cy + t * size.height * 0.47f
                val yRight = cy - t * size.height * 0.47f
                val gate = cy + t * 4.dp.toPx()
                val slack = (1f - pull) * mix(10f, 34f, seed) * density
                val sway = if (busy) kotlin.math.sin((clock * 9f + seed * 6f)) * 5f * density * (1f - pull) else 0f
                val endX = mix(mix(cx * 0.34f, cx - ring - 12.dp.toPx(), seed), cx, pull)
                val endY = mix(mix(yLeft, cy, 0.28f) + slack, gate, pull)
                val ax = mix(cx * 0.2f, cx * 0.5f, pull)
                val ay = yLeft + slack + sway
                val bx = mix(endX - 18.dp.toPx(), cx * 0.62f, pull)
                val by = mix(endY + slack * 0.7f, gate, pull) + sway
                val tone = lerp(if (strong) c.accent else c.text3, if (strong) c.accent else c.text, pull.coerceIn(0f, 1f))
                val alpha = mix(0.55f, if (strong) 1f else 0.42f, pull.coerceIn(0f, 1f))
                val stroke = Stroke((if (strong) 2.2f else 1.2f).dp.toPx(), cap = StrokeCap.Round)
                path.reset()
                path.moveTo(x0, yLeft)
                path.cubicTo(ax, ay, bx, by, endX, endY)
                drawPath(path, tone, alpha, stroke)
                if (through > 0f) {
                    val rx = mix(cx, x1, through)
                    val ry = mix(gate, yRight, through)
                    path.reset()
                    path.moveTo(cx, gate)
                    path.cubicTo(mix(cx, size.width - cx * 0.62f, through), gate, mix(cx, size.width - cx * 0.5f, through), ry, rx, ry)
                    drawPath(path, tone, alpha, stroke)
                }
                if (live && moving && i % 2 == 0) {
                    val u = (clock * mix(0.8f, 1.5f, seed) + seed) % 1f
                    val px: Float
                    val py: Float
                    if (u < 0.5f) {
                        val k = u * 2f
                        px = curve(x0, ax, bx, endX, k)
                        py = curve(yLeft, ay, by, endY, k)
                    } else {
                        val k = u * 2f - 1f
                        px = curve(cx, size.width - cx * 0.62f, size.width - cx * 0.5f, x1, k)
                        py = curve(gate, gate, yRight, yRight, k)
                    }
                    drawCircle(c.accent, 2.6.dp.toPx(), Offset(px, py))
                }
            }
        }
        val fill by animateColorAsState(when {
                live -> c.accent
                busy || locked || failed -> c.raised2
                else -> c.chalk
            }, motion.tween(420), label = "msx-eye")
        val ink by animateColorAsState(when {
                live -> c.onAccent
                busy || locked || failed -> c.text
                else -> c.onChalk
            }, motion.tween(420), label = "msx-eye-ink")
        val edge by animateColorAsState(
            when {
                live -> c.accent
                busy -> c.line2
                failed -> c.bad
                else -> c.text
            },
            motion.tween(420),
            label = "msx-eye-edge",
        )
        val action = stringResource(
            when {
                live -> Res.string.action_disconnect
                busy -> Res.string.action_cancel
                failed -> Res.string.action_retry
                else -> Res.string.action_connect
            },
        )
        val interaction = remember { MutableInteractionSource() }
        Box(
            Modifier
                .size(Eye + 16.dp)
                .noirPress(interaction, 0.94f)
                .background(c.ground, CircleShape)
                .padding(8.dp)
                .clip(CircleShape)
                .background(fill)
                .border(2.dp, edge, CircleShape)
                .semantics { stateDescription = statusTitle }
                .clickable(interaction, noirHighlight(ink.copy(alpha = 0.1f)), enabled = !locked, role = Role.Button) {
                    haptics.heavy()
                    onToggle()
                },
            contentAlignment = Alignment.Center,
        ) {
            if (busy || locked) NoirSpinner(size = Eye, color = c.accent, stroke = 3.dp)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                if (live) NoirOdometer(NoirHomeFormat.elapsed(elapsedSeconds), NoirType.mono(19.sp, FontWeight.SemiBold), color = ink)
                Text(
                    action,
                    style = if (live) NoirType.label(13.sp) else NoirType.headline(18.sp),
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp),
                )
            }
        }
        overlay()
    }
}

private fun reach(bps: Long): Float =
    if (bps <= 0L) 0f else (ln(1f + bps / 1024f) / ln(1f + 131_072f)).coerceIn(0f, 1f)

/** Speed as a tape measure: the tape is pulled out as far as the traffic is fast. Each step is a doubling, not a sum. */
@Composable
internal fun MsxTape(down: Long, up: Long, totalDown: Long, totalUp: Long, live: Boolean, modifier: Modifier = Modifier) {
    val c = Noir.colors
    val motion = Noir.motion
    val pulled by animateFloatAsState(if (live) reach(down) else 0f, motion.spring(0.75f, 90f), label = "msx-tape")
    val sent by animateFloatAsState(if (live) reach(up) else 0f, motion.spring(0.75f, 90f), label = "msx-tape-up")
    val measurer = rememberTextMeasurer()
    val small = NoirType.mono(10.5.sp)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Figure(true, stringResource(Res.string.home_download), down, totalDown, live, Modifier.weight(1f))
            Figure(false, stringResource(Res.string.home_upload), up, totalUp, live, Modifier.weight(1f))
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Canvas(Modifier.fillMaxWidth().height(58.dp)) {
                val tape = 36.dp.toPx()
                val round = CornerRadius(5.dp.toPx())
                drawRoundRect(c.raised, size = Size(size.width, tape), cornerRadius = round)
                val end = pulled * size.width
                if (end > 1f) drawRoundRect(c.accent, size = Size(end, tape), cornerRadius = round)
                val steps = 51
                for (i in 1 until steps) {
                    val x = size.width * i / steps
                    val tall = i % 3 == 0
                    val over = x < end - 1f
                    drawLine(
                        if (over) c.onAccent else if (tall) c.text3 else c.line2,
                        Offset(x, 0f),
                        Offset(x, tape * if (tall) 0.5f else 0.28f),
                        1.4.dp.toPx(),
                    )
                }
                if (live) {
                    val x = (sent * size.width).coerceIn(3.dp.toPx(), size.width - 3.dp.toPx())
                    clipRect(0f, 0f, size.width, tape) {
                        drawLine(if (x < end) c.onAccent else c.text, Offset(x, tape * 0.62f), Offset(x, tape), 4.dp.toPx())
                    }
                }
                for ((text, bytes) in Marks) {
                    val laid = measurer.measure(text, small)
                    drawText(laid, c.text2, Offset(reach(bytes) * size.width - laid.size.width / 2f, tape + 6.dp.toPx()))
                }
            }
        }
    }
}

private val Marks = listOf("8 KB" to 8_192L, "128 KB" to 131_072L, "2 MB" to 2_097_152L, "32 MB" to 33_554_432L)

@Composable
private fun Figure(incoming: Boolean, label: String, bps: Long, total: Long, live: Boolean, modifier: Modifier) {
    val c = Noir.colors
    val (value, unit) = NoirHomeFormat.rate(if (live) bps else 0L)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (incoming) GlassIcons.Down else GlassIcons.Up,
                contentDescription = null,
                tint = if (live) c.accent else c.text3,
                modifier = Modifier.size(12.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(label, style = NoirType.caption(13.sp), color = c.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(verticalAlignment = Alignment.Bottom) {
                NoirOdometer(value, NoirType.mono(30.sp, FontWeight.SemiBold), color = if (live) c.text else c.text3)
                Spacer(Modifier.width(5.dp))
                Text(unit, style = NoirType.mono(12.sp), color = c.text2, maxLines = 1, modifier = Modifier.padding(bottom = 5.dp))
                Spacer(Modifier.weight(1f))
                Text(NoirHomeFormat.bytes(total), style = NoirType.mono(11.sp), color = c.text3, maxLines = 1, modifier = Modifier.padding(bottom = 5.dp))
            }
        }
    }
}
