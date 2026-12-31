package app.msx.domain.config

import kotlin.test.Test
import kotlin.test.assertEquals

class AutoSelectMembersTest {
    private fun server(id: String, ping: Int?) = VpnProfile(
        id = id, name = id, protocol = "vless", address = "$id.example", port = 443, transportLabel = "ws",
        source = ProfileSource.Link("vless://$id@$id.example:443"), addedAt = 0, lastPingMs = ping,
    )

    private fun ids(vararg pings: Int?) = pings.mapIndexed { i, p -> server("s$i", p) }.worthTrying().map { it.id }

    @Test fun deadServersAreLeftOutOnceEnoughAnswered() = assertEquals(listOf("s0", "s1", "s2", "s4"), ids(80, 120, 300, -1, null))

    @Test fun whenTheLineWasDownEverythingStays() = assertEquals(listOf("s0", "s1", "s2"), ids(80, -1, -1))

    @Test fun untestedServersStay() = assertEquals(listOf("s0", "s1"), ids(null, null))
}
