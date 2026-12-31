package app.msx.domain.config

/** So many servers must have answered before the ones that failed their test are left out of the automatic group. */
private const val ENOUGH_ANSWERS = 3

/**
 * The servers the automatic group should spend its time on.
 *
 * On a slow line each dead server in the group costs seconds. A failed test is only a hint, though: with few or no
 * answers the line itself may have been down, so everything stays.
 */
fun List<VpnProfile>.worthTrying(): List<VpnProfile> {
    val answered = count { (it.lastPingMs ?: 0) > 0 }
    return if (answered < ENOUGH_ANSWERS) this else filter { (it.lastPingMs ?: 0) >= 0 }
}
