package app.msx.core

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LinkHealthTest {
    private fun proven() = LinkHealth(0).apply { started(2_000); finished(answered = true, hasNetwork = true) }

    @Test fun firstCheckComesSoonAfterConnecting() {
        val h = LinkHealth(0)
        assertFalse(h.due(1_000, 0, true))
        assertTrue(h.due(2_000, 0, true))
    }

    @Test fun nothingIsAskedWhileDataFlowsOrTheScreenIsOff() {
        val h = proven()
        assertFalse(h.due(60_000, 500, true))
        assertFalse(h.due(70_000, 0, true))
        assertFalse(h.due(200_000, 0, false))
        assertTrue(h.due(200_000, 0, true))
    }

    @Test fun threeMissesInARowMeanDead() {
        val h = proven()
        assertFalse(h.finished(false, true))
        assertFalse(h.finished(false, true))
        assertTrue(h.finished(false, true))
    }

    @Test fun oneAnswerOrNewDataClearsTheMisses() {
        val h = proven()
        repeat(2) { h.finished(false, true) }
        h.finished(true, true)
        assertFalse(h.finished(false, true))
        h.finished(false, true)
        h.due(90_000, 10, true)
        assertFalse(h.finished(false, true))
    }

    @Test fun aLostNetworkIsNotTheServersFault() {
        val h = proven()
        repeat(9) { assertFalse(h.finished(false, hasNetwork = false)) }
    }

    @Test fun aServerThatBlocksTheTestAddressIsNeverCutOff() {
        val h = LinkHealth(0)
        h.due(1_000, 50_000, true)
        repeat(9) { assertFalse(h.finished(false, true)) }
    }

    @Test fun aServerThatOnlyLooksConnectedIsFound() {
        val h = LinkHealth(0)
        h.due(1_000, 300, true)
        assertFalse(h.finished(false, true))
        assertFalse(h.finished(false, true))
        assertTrue(h.finished(false, true))
        assertFalse(h.proven)
    }

    @Test fun afterAMissItLooksAgainQuickly() {
        val h = proven()
        h.started(40_000)
        h.finished(false, true)
        assertFalse(h.due(43_000, 0, true))
        assertTrue(h.due(44_000, 0, true))
    }
}
