package app.msx.domain.config

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ParkedTest {
    @Test fun enginesOfArxNetAreNamedAndNotStarted() {
        assertEquals("Tor", Parked.missingEngine(ProfileSource.Tor))
        assertEquals("Psiphon", Parked.missingEngine(ProfileSource.Psiphon(PsiphonProfile())))
    }

    @Test fun ordinaryServersStart() {
        assertNull(Parked.missingEngine(ProfileSource.Link("vless://id@example.com:443")))
        assertNull(Parked.missingEngine(ProfileSource.Link("hysteria2://pass@example.com:443")))
        assertNull(Parked.missingEngine(ProfileSource.ProxyChain(listOf("a", "b"))))
    }
}
