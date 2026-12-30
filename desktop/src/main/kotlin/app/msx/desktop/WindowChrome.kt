package app.msx.desktop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowScope
import androidx.compose.ui.window.WindowState
import app.msx.desktop.core.Os
import app.msx.shared.resources.Res
import app.msx.shared.resources.ic_msx_mark
import org.jetbrains.compose.resources.painterResource
import java.awt.MouseInfo

private fun WindowState.toggleMaximize() {
    placement = if (placement == WindowPlacement.Floating) WindowPlacement.Maximized else WindowPlacement.Floating
}

/** Express only real window-manager actions. The regular Escape/back path is untouched. */
internal fun handleChromeShortcut(event: KeyEvent, os: Os, state: WindowState, onClose: () -> Unit): Boolean {
    if (event.type != KeyEventType.KeyUp || event.isCtrlPressed || event.isShiftPressed) return false
    return when {
        os == Os.MACOS && event.isMetaPressed && !event.isAltPressed && event.key == Key.W -> {
            onClose(); true
        }
        os == Os.MACOS && event.isMetaPressed && !event.isAltPressed && event.key == Key.M -> {
            state.isMinimized = true; true
        }
        os != Os.MACOS && event.isAltPressed && !event.isMetaPressed && event.key == Key.F4 -> {
            onClose(); true
        }
        os == Os.LINUX && event.isAltPressed && !event.isMetaPressed && event.key == Key.F9 -> {
            state.isMinimized = true; true
        }
        os == Os.LINUX && event.isAltPressed && !event.isMetaPressed && event.key == Key.F10 -> {
            state.toggleMaximize(); true
        }
        else -> false
    }
}

@Composable
internal fun WindowScope.ArxWindowChrome(state: WindowState, os: Os, languageTag: String, onClose: () -> Unit) {
    val labels = captionLabels(languageTag)
    // Keep physical caption-control placement on the conventional side even in the RTL UI.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
            Row(
                Modifier.fillMaxWidth().height(56.dp)
                    // Compose supplies a native-window edge resizer for an undecorated resizable frame.
                    // Leave space for its 8dp edges: caption buttons never overlap them.
                    .padding(start = 8.dp, end = 8.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val onToggleMaximize = { state.toggleMaximize() }
                if (os == Os.MACOS) CaptionControls(state, os, labels, onClose)
                val dragArea = Modifier.weight(1f).fillMaxHeight().captionDoubleClick(onToggleMaximize)
                if (state.placement == WindowPlacement.Floating) {
                    WindowDraggableArea(dragArea) { ChromeWordmark() }
                } else {
                    // Don't move a maximized peer manually. Restore via the button/double-click first.
                    Box(dragArea, propagateMinConstraints = true) { ChromeWordmark() }
                }
                if (os != Os.MACOS) CaptionControls(state, os, labels, onClose)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun ChromeWordmark() {
    Row(Modifier.fillMaxHeight().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(Res.drawable.ic_msx_mark), contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text("ARX VPN", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun CaptionControls(state: WindowState, os: Os, labels: CaptionLabels, onClose: () -> Unit) {
    val floating = state.placement == WindowPlacement.Floating
    Row(verticalAlignment = Alignment.CenterVertically) {
        captionActions(os).forEach { action ->
            val label = when (action) {
                CaptionAction.Close -> labels.close
                CaptionAction.Minimize -> labels.minimize
                CaptionAction.MaximizeRestore -> if (floating) labels.maximize else labels.restore
            }
            IconButton(
                onClick = {
                    when (action) {
                        CaptionAction.Close -> onClose()
                        CaptionAction.Minimize -> state.isMinimized = true
                        CaptionAction.MaximizeRestore -> state.toggleMaximize()
                    }
                },
                modifier = Modifier.size(48.dp).semantics { contentDescription = label },
            ) {
                val color = MaterialTheme.colorScheme.onSurface
                Canvas(Modifier.size(16.dp)) {
                    val stroke = 1.5.dp.toPx()
                    val left = size.width * .20f
                    val right = size.width * .80f
                    val top = size.height * .20f
                    val bottom = size.height * .80f
                    when (action) {
                        CaptionAction.Close -> {
                            drawLine(color, Offset(left, top), Offset(right, bottom), strokeWidth = stroke)
                            drawLine(color, Offset(left, bottom), Offset(right, top), strokeWidth = stroke)
                        }
                        CaptionAction.Minimize ->
                            drawLine(color, Offset(left, size.height * .65f), Offset(right, size.height * .65f), strokeWidth = stroke)
                        CaptionAction.MaximizeRestore -> if (floating) {
                            drawRect(color, Offset(left, top), Size(right - left, bottom - top), style = Stroke(stroke))
                        } else {
                            // Two outlined, offset rectangles indicate restore.
                            val shift = size.width * .16f
                            drawLine(color, Offset(left + shift, top), Offset(right, top), strokeWidth = stroke)
                            drawLine(color, Offset(right, top), Offset(right, bottom - shift), strokeWidth = stroke)
                            drawRect(color, Offset(left, top + shift), Size(right - left - shift, bottom - top - shift), style = Stroke(stroke))
                        }
                    }
                }
            }
        }
    }
}

/** Observe double clicks without consuming the pointer sequence used by WindowDraggableArea. */
@Composable
private fun Modifier.captionDoubleClick(onToggle: () -> Unit): Modifier {
    val toggle by rememberUpdatedState(onToggle)
    return pointerInput(Unit) {
        val clicks = CaptionDoubleClick(
            slop = 6.0,
            minIntervalMs = viewConfiguration.doubleTapMinTimeMillis,
            maxIntervalMs = viewConfiguration.doubleTapTimeoutMillis,
        )
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull()
                val screen = runCatching { MouseInfo.getPointerInfo()?.location }.getOrNull()
                if (change == null || screen == null) {
                    clicks.cancel()
                    continue
                }
                when (event.type) {
                    PointerEventType.Press -> if (event.buttons.isPrimaryPressed) {
                        clicks.press(screen.x, screen.y, change.uptimeMillis)
                    } else clicks.cancel()
                    PointerEventType.Move -> clicks.move(screen.x, screen.y)
                    PointerEventType.Release -> if (clicks.release(screen.x, screen.y, change.uptimeMillis)) toggle()
                }
            }
        }
    }
}
