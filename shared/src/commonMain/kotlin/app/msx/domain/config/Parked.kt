package app.msx.domain.config

/**
 * What is not steady enough for the main version. The code stays and servers that are already saved keep working;
 * only the ways to add new ones are hidden. The develop branch turns this on.
 */
object Parked {
    /** Tor, Psiphon and WARP inside the app. */
    const val FREE_NETWORKS = false
}
