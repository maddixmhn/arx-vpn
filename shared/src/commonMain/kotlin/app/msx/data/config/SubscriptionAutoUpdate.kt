package app.msx.data.config

import app.msx.data.net.PingCoordinator
import app.msx.domain.model.AppSettings
import app.msx.platform.currentTimeMillis
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object SubscriptionAutoUpdate {
    data class AfterUpdate(
        val test: Boolean,
        val removeInvalid: Boolean,
        val sort: Boolean,
        val concurrency: Int,
        val delayUrl: String,
        val detectCountry: Boolean,
    )

    private val lock = Mutex()

    fun afterUpdateOf(settings: AppSettings) = AfterUpdate(
        test = settings.autoTestAfterUpdate,
        removeInvalid = settings.autoRemoveInvalidAfterTest,
        sort = settings.autoSortAfterTest,
        concurrency = settings.realPingConcurrency,
        delayUrl = settings.delayTestUrl,
        detectCountry = settings.detectServerLocation,
    )

    suspend fun runDue(repository: ConfigRepository, settings: AppSettings): Int = lock.withLock {
        if (!settings.autoUpdateSubscriptions) return@withLock 0
        refreshSources(repository)
        val updated = repository.updateDueSubscriptions(settings.subscriptionUpdateIntervalHours)
        if (updated > 0 && startTest(repository, afterUpdateOf(settings))) {
            PingCoordinator.progress.first { it == null }
        }
        updated
    }

    // The signed list of sources: every six hours, and again at the next check when it could not be read.
    private suspend fun refreshSources(repository: ConfigRepository) {
        val now = currentTimeMillis()
        val last = repository.getExtra(FEED_READ_AT)?.toLongOrNull() ?: 0L
        if (now - last in 0 until FEED_EVERY_MS) return
        val feed = fetchFeed() ?: return
        repository.offerSources(feed.sources)
        repository.putExtra(FEED_READ_AT, now.toString())
    }

    private const val FEED_READ_AT = "feed_read_at"
    private const val FEED_EVERY_MS = 6 * 3_600_000L

    fun startTest(repository: ConfigRepository, plan: AfterUpdate): Boolean {
        if (!plan.test || PingCoordinator.progress.value != null) return false
        val disabled = repository.subscriptions.value.filterNot { it.enabled }.map { it.id }.toSet()
        val profiles = repository.profiles.value.filterNot { it.subscriptionId in disabled }
        if (profiles.isEmpty()) return false
        PingCoordinator.start(
            profiles = profiles,
            useRealDelay = true,
            concurrency = plan.concurrency,
            delayUrl = plan.delayUrl,
            chainConfig = repository::chainProbeConfig,
            clearPings = { repository.clearPings(it, persist = false) },
            detectCountry = plan.detectCountry,
            onResult = { id, ms, cc -> repository.setPing(id, ms, cc, persist = false) },
            flush = { repository.flushProfiles() },
            onFinished = { afterTest(repository, plan.removeInvalid, plan.sort) },
        )
        return true
    }

    fun afterTest(repository: ConfigRepository, removeInvalid: Boolean, sort: Boolean) {
        val reachable = repository.profiles.value.any { (it.lastPingMs ?: 0) > 0 }
        if (removeInvalid && reachable) repository.removeInvalid(subscribedOnly = true)
        if (sort) repository.sortByTestResults()
    }
}
