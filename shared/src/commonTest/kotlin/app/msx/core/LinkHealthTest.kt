package app.msx.core

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LinkHealthTest {
    private fun proven() = LinkHealth(0).apply { started(2_000); finished(answered = true, hasNetwork = true, now = 2_500) }

    @Test fun firstCheckComesSoonAfterConnecting() {
        val h = LinkHealth(0)
        assertFalse(h.due(1_000, 0, true))
        assertTrue(h.due(2_000, 0, true))
    }

    @Test fun nothingIsAskedWhileDataFlowsOrTheScreenIsOff() {
        val h = proven()
        assertFalse(h.due(60_000, 5_000, true))
        assertFalse(h.due(70_000, 0, true))
        assertFalse(h.due(200_000, 0, false))
        assertTrue(h.due(200_000, 0, true))
    }

    /** Well after the first minute, and long after the last data. */
    private val late = 100_000L

    @Test fun fourMissesInARowMeanDead() {
        val h = proven()
        repeat(3) { assertFalse(h.finished(false, true, late)) }
        assertTrue(h.finished(false, true, late))
    }

    @Test fun nothingIsGivenUpInTheFirstMinute() {
        val h = proven()
        repeat(9) { assertFalse(h.finished(false, true, 59_000)) }
        assertTrue(h.finished(false, true, 61_000))
    }

    @Test fun aServerThatBroughtDataAMomentAgoIsKept() {
        val h = proven()
        h.due(late - 5_000, 5_000, true)
        repeat(9) { assertFalse(h.finished(false, true, late)) }
        assertTrue(h.finished(false, true, late + 20_000))
    }

    @Test fun oneAnswerOrNewDataClearsTheMisses() {
        val h = proven()
        repeat(3) { h.finished(false, true, late) }
        h.finished(true, true, late)
        assertFalse(h.finished(false, true, late))
        repeat(2) { h.finished(false, true, late) }
        h.due(late, 5_000, true)
        assertFalse(h.finished(false, true, late + 30_000))
    }

    /** It answered once, then it only dripped: the phone said "connected" and nothing opened. */
    @Test fun aServerThatOnlyDripsIsGivenUp() {
        val h = proven()
        var now = late
        repeat(3) { now += 9_000; h.due(now, 60, true); assertFalse(h.finished(false, true, now)) }
        now += 9_000
        h.due(now, 60, true)
        assertTrue(h.finished(false, true, now))
    }

    @Test fun aVerySlowServerThatStillLoadsIsKept() {
        val h = proven()
        var now = late
        repeat(30) { now += 1_000; h.due(now, 1_000, true); if (it % 9 == 8) assertFalse(h.finished(false, true, now)) }
    }

    @Test fun aLostNetworkIsNotTheServersFault() {
        val h = proven()
        repeat(9) { assertFalse(h.finished(false, hasNetwork = false, now = late)) }
    }

    @Test fun aServerThatBlocksTheTestAddressIsNeverCutOff() {
        val h = LinkHealth(0)
        h.due(1_000, 50_000, true)
        repeat(9) { assertFalse(h.finished(false, true, late)) }
    }

    @Test fun aServerThatOnlyLooksConnectedIsFound() {
        val h = LinkHealth(0)
        h.due(1_000, 300, true)
        repeat(3) { assertFalse(h.finished(false, true, late)) }
        assertTrue(h.finished(false, true, late))
        assertFalse(h.proven)
    }

    @Test fun afterAMissItLooksAgainQuickly() {
        val h = proven()
        h.started(40_000)
        h.finished(false, true, 40_000)
        assertFalse(h.due(43_000, 0, true))
        assertTrue(h.due(44_000, 0, true))
    }
}
