package app.msx.ui.servers

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import app.msx.shared.resources.Res
import app.msx.shared.resources.*
import app.msx.ui.glass.GlassIcons
import org.jetbrains.compose.resources.stringResource

/** One line above the list: lowest ping first, hide the servers that failed, a second hop. The same in every design. */
@Composable
internal fun ServerListTools(
    deadCount: Int,
    hideDead: Boolean,
    hopsOn: Boolean,
    onSort: () -> Unit,
    onHideDead: () -> Unit,
    onHops: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Tool(stringResource(Res.string.sort_lowest_ping), false, GlassIcons.Sort, null, onSort)
        Tool(stringResource(Res.string.hide_dead), hideDead, GlassIcons.Funnel, deadCount.takeIf { it > 0 }, onHideDead)
        Tool(stringResource(Res.string.hops_title), hopsOn, GlassIcons.Link, null, onHops)
    }
}

@Composable
private fun Tool(label: String, on: Boolean, icon: ImageVector, count: Int?, onClick: () -> Unit) {
    if (app.msx.ui.noir.Noir.active) {
        app.msx.ui.noir.NoirChip(label = label, selected = on, onClick = onClick, count = count, leading = icon)
    } else {
        FilterChip(
            selected = on,
            onClick = onClick,
            label = { Text(if (count == null) label else "$label  $count") },
            leadingIcon = { Icon(icon, contentDescription = null) },
        )
    }
}
