package app.msx.core

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StartGateTest {
    @Test fun theSecondStartAfterAKillIsTurnedAway() {
        val gate = StartGate()
        assertTrue(gate.enter(3))
        assertFalse(gate.enter(3))
    }

    @Test fun aFinishedStartLetsTheNextOneIn() {
        val gate = StartGate()
        gate.enter(3); gate.leave(3)
        assertTrue(gate.enter(3))
    }

    @Test fun aCancelledStartNeitherBlocksNorReleasesTheNewOne() {
        val gate = StartGate()
        gate.enter(3)
        assertTrue(gate.enter(4))
        gate.leave(3)
        assertFalse(gate.enter(4))
    }
}
