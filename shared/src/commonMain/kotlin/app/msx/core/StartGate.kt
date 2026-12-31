package app.msx.core

import kotlinx.coroutines.flow.MutableStateFlow

/**
 * One start at a time. After the app was killed, Android and our own watcher both start the service again within a
 * few milliseconds; the second start closed the tunnel of the first, and then both went down.
 *
 * [mark] is the number of stops so far: a start that belongs to an older mark was cancelled by the user and does not
 * hold back a new one.
 */
class StartGate {
    private val running = MutableStateFlow<Long?>(null)

    fun enter(mark: Long): Boolean {
        while (true) {
            val now = running.value
            if (now == mark) return false
            if (running.compareAndSet(now, mark)) return true
        }
    }

    fun leave(mark: Long) { running.compareAndSet(mark, null) }
}
