package app.msx.domain.config

/** What the server list shows, and which servers a connection passes. No screen and no storage in here, so it can be tested. */
object ServerListView {
    /** Failed the last test. Zero and "never tested" are not failures. */
    fun isDead(profile: VpnProfile): Boolean = (profile.lastPingMs ?: 0) < 0

    /** Lowest ping first, then the servers nobody tested yet, then the ones that failed. */
    fun rank(pingMs: Int?): Int = when {
        pingMs == null || pingMs == 0 -> Int.MAX_VALUE - 1
        pingMs < 0 -> Int.MAX_VALUE
        else -> pingMs
    }

    /**
     * Without the servers that failed. The chosen server always stays, and a list in which all failed is shown whole:
     * then the network is the likelier cause.
     */
    fun visible(all: List<VpnProfile>, hideDead: Boolean, activeId: String?): List<VpnProfile> {
        if (!hideDead) return all
        val alive = all.filter { !isDead(it) || it.id == activeId }
        return if (alive.none { !isDead(it) }) all else alive
    }

    /** Can stand in a chain with others. */
    fun canChain(profile: VpnProfile): Boolean =
        profile.rawPayload() != null && !profile.isLocked && (!profile.isCustom || profile.isServerless) &&
            !profile.isManagedTunnel && !profile.isProxyChain && !profile.isCrossChain && !profile.isSingBoxConfig &&
            !profile.isAutoSelect && !profile.isSystemIkev2 && !profile.isOpenConnect

    /** Best helper first: Cloudflare WARP, which has no operator who knows the person, then the quickest working server. */
    fun helpers(all: List<VpnProfile>, chosenId: String?): List<VpnProfile> =
        all.filter { it.id != chosenId && canChain(it) && !isDead(it) }
            .sortedWith(compareBy({ !isWarp(it) }, { rank(it.lastPingMs) }))

    fun isWarp(profile: VpnProfile): Boolean =
        runCatching { profile.linkServer?.isWarp == true }.getOrDefault(false)

    /** The way through: entry, the chosen server, exit. The same server without hops. */
    fun hops(chosenId: String, entryId: String, exitId: String): List<String> =
        listOf(entryId, chosenId, exitId).filter { it.isNotBlank() }.distinct()
            .let { way -> if (chosenId in way) way else way + chosenId }
}
