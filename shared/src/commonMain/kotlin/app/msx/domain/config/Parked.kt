package app.msx.domain.config

/**
 * What is not steady enough for the main version. The code stays and servers that are already saved keep working;
 * only the ways to add new ones are hidden. The develop branch turns this on.
 */
object Parked {
    /**
     * Tor, Psiphon, WARP, DNS tunnels, OpenConnect and SNI spoofing. They live in ARX Net: their programs are not in
     * the packages of this app (tools/get-cores.sh), so they can neither be added nor started here.
     */
    const val FREE_NETWORKS = false

    /** Core B as a choice for a subscription. Links that only Core B can read still run on it. */
    const val CORE_CHOICE = false

    /** The name of the engine this server needs and this app does not carry, or null when it can start. */
    fun missingEngine(source: ProfileSource): String? = when {
        FREE_NETWORKS -> null
        source is ProfileSource.Tor || source is ProfileSource.Psiphon || source is ProfileSource.DnsTunnel ||
            source is ProfileSource.MasterDns || source is ProfileSource.OpenConnect || source is ProfileSource.SniSpoof ->
            VpnProfile.engineLabelOf(source)
        else -> null
    }

    /** The looks Glass, Pixel and Old. The main version offers Noir, and Bento, the look of the first ARX VPN. */
    const val MORE_LOOKS = false

    /** Motion that never stops while nothing happens. It redraws the screen all day and makes weak phones slow. */
    const val ENDLESS_MOTION = false

    fun offers(design: app.msx.domain.model.AppDesign, selected: app.msx.domain.model.AppDesign): Boolean =
        MORE_LOOKS || design == selected || design == app.msx.domain.model.AppDesign.Noir || design == app.msx.domain.model.AppDesign.Bento
}
