package app.msx.ui.navigation

import app.msx.domain.model.NavTab
import app.msx.shared.resources.Res
import app.msx.shared.resources.ic_description
import app.msx.shared.resources.ic_dns
import app.msx.shared.resources.ic_encrypted
import app.msx.shared.resources.ic_fill_alt_route
import app.msx.shared.resources.ic_fill_apps
import app.msx.shared.resources.ic_home
import app.msx.shared.resources.ic_map
import app.msx.shared.resources.ic_settings
import app.msx.shared.resources.ic_speed
import app.msx.shared.resources.ic_sync
import app.msx.shared.resources.nav_apps
import app.msx.shared.resources.nav_home
import app.msx.shared.resources.nav_locked
import app.msx.shared.resources.nav_logs
import app.msx.shared.resources.nav_map
import app.msx.shared.resources.nav_routing
import app.msx.shared.resources.nav_servers
import app.msx.shared.resources.nav_settings
import app.msx.shared.resources.nav_speed
import app.msx.shared.resources.nav_subs
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

enum class TopDestination(
    val labelRes: StringResource,
    val icon: DrawableResource,
    val tab: NavTab,
) {
    Home(Res.string.nav_home, Res.drawable.ic_home, NavTab.Home),
    Servers(Res.string.nav_servers, Res.drawable.ic_dns, NavTab.Servers),
    Subscriptions(Res.string.nav_subs, Res.drawable.ic_sync, NavTab.Subscriptions),
    Vault(Res.string.nav_locked, Res.drawable.ic_encrypted, NavTab.Vault),
    SpeedTest(Res.string.nav_speed, Res.drawable.ic_speed, NavTab.SpeedTest),
    Map(Res.string.nav_map, Res.drawable.ic_map, NavTab.Map),
    Logs(Res.string.nav_logs, Res.drawable.ic_description, NavTab.Logs),
    Routing(Res.string.nav_routing, Res.drawable.ic_fill_alt_route, NavTab.Routing),
    Apps(Res.string.nav_apps, Res.drawable.ic_fill_apps, NavTab.Apps),
    Settings(Res.string.nav_settings, Res.drawable.ic_settings, NavTab.Settings);

    companion object {
        fun of(tab: NavTab): TopDestination = entries.first { it.tab == tab }
    }
}
