package app.msx.ui.noir

import app.msx.shared.resources.ic_msx_glyph
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.ui.layout.ContentScale
import org.jetbrains.compose.resources.stringResource
import app.msx.shared.resources.about_home
import app.msx.shared.resources.about_own
import app.msx.shared.resources.about_servers
import app.msx.shared.resources.about_shot_home
import app.msx.shared.resources.about_shot_own
import app.msx.shared.resources.about_shot_servers
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.msx.shared.resources.Res
import app.msx.ui.glass.GlassIcons
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun NoirToolsVaultActions(
    createLabel: String,
    importLabel: String,
    onCreate: () -> Unit,
    onImport: () -> Unit,
) {
    Column(
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        NoirButton(
            text = createLabel,
            onClick = onCreate,
            modifier = Modifier.fillMaxWidth(),
            kind = NoirButtonKind.Accent,
            icon = GlassIcons.Lock,
            height = 54.dp,
        )
        NoirButton(
            text = importLabel,
            onClick = onImport,
            modifier = Modifier.fillMaxWidth(),
            kind = NoirButtonKind.Secondary,
            icon = GlassIcons.Download,
            height = 54.dp,
        )
    }
}

@Composable
internal fun NoirToolsVaultEmpty(title: String, body: String) {
    val c = Noir.colors
    NoirCard(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 26.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(64.dp)
                .clip(NoirShapes.pill)
                .background(c.raised2)
                .border(1.dp, c.line2, NoirShapes.pill),
            contentAlignment = Alignment.Center,
        ) {
            Icon(GlassIcons.LockShield, contentDescription = null, tint = c.accent, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(title, style = NoirType.title(22.sp), color = c.text, textAlign = TextAlign.Center)
        Text(body, style = NoirType.body(14.sp), color = c.text2, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun NoirToolsAboutHero(name: String, version: String, builtOn: String) {
    val c = Noir.colors
    Column(
        Modifier.fillMaxWidth().padding(bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(230.dp), contentAlignment = Alignment.Center) {
            MsxWeave(c.text, c.accent, Modifier.matchParentSize(), animate = Noir.motion.animate)
            Box(
                Modifier.background(c.ground, RoundedCornerShape(34.dp)).padding(8.dp).size(96.dp).clip(RoundedCornerShape(26.dp)).background(c.accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(Res.drawable.ic_msx_glyph), contentDescription = null, tint = c.onAccent, modifier = Modifier.size(56.dp))
            }
        }
        Text(name, style = NoirType.wide(44.sp), color = c.text, textAlign = TextAlign.Center)
        NoirBadge(version, color = c.onAccent, container = c.accent)
        Text(builtOn, style = NoirType.body(14.sp), color = c.text2, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 32.dp))
    }
}

/** The app in pictures. Every one is a real screen, taken by tools/look.sh. */
@Composable
internal fun NoirAboutGallery() {
    val c = Noir.colors
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        listOf(
            Res.drawable.about_home to Res.string.about_shot_home,
            Res.drawable.about_own to Res.string.about_shot_own,
            Res.drawable.about_servers to Res.string.about_shot_servers,
        ).forEach { (picture, caption) ->
            val label = stringResource(caption)
            Column(Modifier.width(196.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(
                    painterResource(picture),
                    contentDescription = label,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth().clip(shape).border(1.dp, c.line2, shape),
                )
                Text(label, style = NoirType.label(14.sp), color = c.text2)
            }
        }
    }
}
