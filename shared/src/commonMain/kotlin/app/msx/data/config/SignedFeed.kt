package app.msx.data.config

import app.msx.platform.httpJson
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.coroutines.CancellationException

internal expect fun verifiedFeed(envelope: String): String?

@Serializable
internal data class FeedSource(
    val name: String,
    val url: String,
    val lowTrust: Boolean = false,
    val kind: String = "v2ray",
)

@Serializable
internal data class SignedFeed(val news: Map<String, String> = emptyMap(), val sources: List<FeedSource> = emptyList())

internal val feedJson = Json { ignoreUnknownKeys = true }

internal suspend fun fetchFeed(): SignedFeed? = try {
    val result = httpJson("GET", "https://raw.githubusercontent.com/maddixmhn/arx-vpn/main/content/catalogue.signed", emptyMap(), null)
    require(result.code == 200)
    verifiedFeed(result.body)?.let { feedJson.decodeFromString<SignedFeed>(it) }
        ?.takeIf { feed -> feed.sources.all { it.url.startsWith("https://") && it.name.isNotBlank() } }
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    null
}
