package app.msx.domain.config

/**
 * What is not steady enough for the main version. The code stays and servers that are already saved keep working;
 * only the ways to add new ones are hidden. The develop branch turns this on.
 */
object Parked {
    /** Tor, Psiphon and WARP inside the app. */
    const val FREE_NETWORKS = false

    /** The looks Glass, Pixel and Old. The main version offers Noir, and Bento, the look of the first ARX VPN. */
    const val MORE_LOOKS = false

    /** Motion that never stops while nothing happens. It redraws the screen all day and makes weak phones slow. */
    const val ENDLESS_MOTION = false

    fun offers(design: app.msx.domain.model.AppDesign, selected: app.msx.domain.model.AppDesign): Boolean =
        MORE_LOOKS || design == selected || design == app.msx.domain.model.AppDesign.Noir || design == app.msx.domain.model.AppDesign.Bento
}
