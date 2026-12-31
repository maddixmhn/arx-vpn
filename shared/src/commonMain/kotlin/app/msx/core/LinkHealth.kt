package app.msx.core

/**
 * Decides when a connected tunnel deserves a check, and when it counts as dead.
 *
 * Nothing is asked while data comes in or the screen is off. Some servers block the test address and still carry
 * everything else, so a server that never answered the check is judged by the data it brought: none at all means it
 * only looks connected, and the phone would be without internet.
 */
class LinkHealth(private val startedAt: Long) {
    private var lastDataAt = startedAt
    private var lastCheckAt: Long? = null
    private var misses = 0
    private var received = 0L

    /** True once the test address has answered through this tunnel. */
    var proven = false
        private set

    fun due(now: Long, down: Long, awake: Boolean): Boolean {
        if (down > 0) {
            received += down
            lastDataAt = now
            if (proven || received >= CARRIES_BYTES) misses = 0
        }
        if (!awake) return false
        val last = lastCheckAt ?: return now - startedAt >= FIRST_CHECK_MS
        if (now - lastDataAt < QUIET_MS && proven) return false
        return now - last >= if (misses > 0) RECHECK_MS else CHECK_EVERY_MS
    }

    fun started(now: Long) {
        lastCheckAt = now
    }

    /** Returns true when the tunnel is dead and has to be built again. */
    fun finished(answered: Boolean, hasNetwork: Boolean): Boolean {
        if (answered) {
            proven = true
            misses = 0
            return false
        }
        if (!hasNetwork || (!proven && received >= CARRIES_BYTES)) return false
        misses++
        return misses >= MISSES
    }

    companion object {
        const val FIRST_CHECK_MS = 2_000L
        const val QUIET_MS = 20_000L
        const val CHECK_EVERY_MS = 30_000L
        const val RECHECK_MS = 4_000L
        const val MISSES = 3

        /** Less than this is only the answer of a handshake. */
        const val CARRIES_BYTES = 4_096L
    }
}
