package app.msx.ui.noir

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.msx.ui.navigation.TopDestination
import app.msx.ui.onboarding.TourTargets
import app.msx.ui.onboarding.tourTarget
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** From this width on, the window is used side by side. */
internal val NoirWideWidth = 900.dp
internal val NoirWideHome = 400.dp

/** The tabs at the side of a wide window. Home has no row of its own there: it is always in view. */
@Composable
internal fun NoirRail(tabs: List<TopDestination>, current: TopDestination, onSelect: (TopDestination) -> Unit) {
    val look = LocalNoirLook.current
    val c = look.colors
    Column(
        Modifier.width(188.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(start = 16.dp, top = 20.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        tabs.filter { it != TopDestination.Home }.forEach { dest ->
            val chosen = dest == current
            val tint by animateColorAsState(if (chosen) c.onChalk else c.text2, look.motion.tween(220), label = "noir-rail-tint")
            val ground by animateColorAsState(if (chosen) c.chalk else c.chalk.copy(alpha = 0f), look.motion.tween(220), label = "noir-rail-ground")
            val interaction = remember { MutableInteractionSource() }
            Row(
                Modifier
                    .fillMaxWidth()
                    .tourTarget(TourTargets.nav(dest.name))
                    .noirPress(interaction, 0.97f)
                    .clip(NoirShapes.pill)
                    .background(ground)
                    .clickable(interactionSource = interaction, indication = null, role = Role.Tab) { onSelect(dest) }
                    .semantics { selected = chosen }
                    .heightIn(min = 46.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(dest.icon), contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                Text(stringResource(dest.labelRes), color = tint, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
