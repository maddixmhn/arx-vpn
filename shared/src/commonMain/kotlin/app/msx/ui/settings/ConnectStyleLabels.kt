package app.msx.ui.settings

import app.msx.domain.model.ConnectButtonStyle
import app.msx.shared.resources.Res
import app.msx.shared.resources.connect_style_bar
import app.msx.shared.resources.connect_style_hero
import app.msx.shared.resources.connect_style_icon
import app.msx.shared.resources.connect_style_pill
import app.msx.shared.resources.connect_style_ring
import app.msx.shared.resources.connect_style_switch
import org.jetbrains.compose.resources.StringResource

fun ConnectButtonStyle.labelRes(): StringResource = when (this) {
    ConnectButtonStyle.Pill -> Res.string.connect_style_pill
    ConnectButtonStyle.Hero -> Res.string.connect_style_hero
    ConnectButtonStyle.Ring -> Res.string.connect_style_ring
    ConnectButtonStyle.Bar -> Res.string.connect_style_bar
    ConnectButtonStyle.Icon -> Res.string.connect_style_icon
    ConnectButtonStyle.Switch -> Res.string.connect_style_switch
}
