package app.msx.ui.servers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.msx.domain.config.ServerListView
import app.msx.domain.config.VpnProfile
import app.msx.shared.resources.Res
import app.msx.shared.resources.*
import app.msx.ui.platform.rememberAppSheetState
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * A second hop around whichever server is chosen. Behind it ("extra security") the operator of a public server sees
 * only the next hop, not the pages; in front of it ("unblocker") a blocked server is reached through one that works.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HopsSheet(
    servers: List<VpnProfile>,
    chosen: VpnProfile?,
    entryId: String,
    exitId: String,
    onChange: (entryId: String, exitId: String) -> Unit,
    onAddWarp: () -> Unit,
    onSave: (memberIds: List<String>, name: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val helpers = remember(servers, chosen?.id) { ServerListView.helpers(servers, chosen?.id).take(40) }
    val exits = remember(helpers, chosen) {
        helpers.filter { !it.needsUdpHop || chosen == null || chosen.carriesUdpHop }
    }
    val entries = remember(helpers, chosen) {
        helpers.filter { chosen == null || !chosen.needsUdpHop || it.carriesUdpHop }
    }
    val hasWarp = helpers.any(ServerListView::isWarp)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberAppSheetState()) {
        LazyColumn(
            Modifier.fillMaxWidth().heightIn(max = 620.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        ) {
            item("head") {
                Text(
                    stringResource(Res.string.hops_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (chosen != null && !ServerListView.canChain(chosen)) {
                item("cannot") { Note(Res.string.hops_not_for_this) }
            }
            if (!hasWarp && app.msx.domain.config.Parked.FREE_NETWORKS) {
                item("warp") {
                    Column {
                        Note(Res.string.hops_warp_note)
                        TextButton(onClick = onAddWarp) { Text(stringResource(Res.string.hops_add_warp)) }
                    }
                }
            }
            hop("exit", Res.string.hops_exit, Res.string.hops_exit_note, exits, exitId) { id ->
                onChange(entryId.takeIf { it != id }.orEmpty(), id)
            }
            hop("entry", Res.string.hops_entry, Res.string.hops_entry_note, entries, entryId) { id ->
                onChange(id, exitId.takeIf { it != id }.orEmpty())
            }
            val way = chosen?.takeIf(ServerListView::canChain)
                ?.let { ServerListView.hops(it.id, entryId, exitId) }
                ?.filter { id -> servers.any { it.id == id } }.orEmpty()
            if (way.size > 1) {
                item("save") {
                    val name = way.mapNotNull { id -> servers.firstOrNull { it.id == id }?.name }.joinToString(" + ")
                    TextButton(onClick = { onSave(way, name) }) { Text(stringResource(Res.string.hops_save)) }
                }
            }
        }
    }
}

private fun LazyListScope.hop(
    key: String,
    title: StringResource,
    note: StringResource,
    options: List<VpnProfile>,
    picked: String,
    onPick: (String) -> Unit,
) {
    item("$key-title") {
        Column {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Note(note)
        }
    }
    if (picked.isNotBlank()) {
        item("$key-off") { TextButton(onClick = { onPick("") }) { Text(stringResource(Res.string.hops_off)) } }
    }
    if (options.isEmpty()) item("$key-none") { Note(Res.string.hops_none) }
    items(options, key = { "$key-${it.id}" }) { p ->
        ChainCandidateRow(p, leading = if (p.id == picked) "✓" else "+", picked = p.id == picked) {
            onPick(if (p.id == picked) "" else p.id)
        }
    }
}

@Composable
private fun Note(text: StringResource) = Text(
    stringResource(text),
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)
