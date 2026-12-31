package app.msx.core

import app.msx.domain.config.ServerListView
import app.msx.domain.config.VpnProfile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ServerListViewTest {
    private fun server(id: String, ping: Int?) = VpnProfile.fromLink(
        "vless://11111111-1111-1111-1111-111111111111@192.0.2.1:443?security=tls&sni=example.com#$id", id = id, addedAt = 0,
    ).copy(lastPingMs = ping)

    private val list = listOf(server("dead", -1), server("new", null), server("slow", 900), server("fast", 80))

    private fun shown(hide: Boolean, active: String? = null, from: List<VpnProfile> = list) =
        ServerListView.visible(from, hide, active).map { it.id }

    @Test fun failedServersAreHiddenAndUntestedOnesStay() = assertEquals(listOf("new", "slow", "fast"), shown(true))

    @Test fun withTheButtonOffEverythingShows() = assertEquals(list.map { it.id }, shown(false))

    @Test fun theChosenServerNeverDisappears() = assertTrue("dead" in shown(true, active = "dead"))

    @Test fun whenAllFailedTheListIsNotEmpty() = assertEquals(listOf("a", "b"), shown(true, from = listOf(server("a", -1), server("b", -1))))

    @Test fun lowestPingComesFirstAndFailedLast() =
        assertEquals(listOf("fast", "slow", "new", "dead"), list.sortedBy { ServerListView.rank(it.lastPingMs) }.map { it.id })

    @Test fun theSecondHopStandsWhereItBelongs() {
        assertEquals(listOf("mine", "warp"), ServerListView.hops("mine", "", "warp"))
        assertEquals(listOf("helper", "mine"), ServerListView.hops("mine", "helper", ""))
        assertEquals(listOf("mine"), ServerListView.hops("mine", "", ""))
        assertEquals(listOf("mine"), ServerListView.hops("mine", "mine", "mine"))
    }

    @Test fun aServerThatFailedIsNoHelper() {
        assertEquals(listOf("fast", "slow", "new"), ServerListView.helpers(list, null).map { it.id })
        assertFalse(ServerListView.helpers(list, "fast").any { it.id == "fast" })
    }
}
