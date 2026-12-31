package app.msx.domain.config

// Many public proxy lists are only "address:port", one per line. The name of the file says what they are.
object ProxyLines {
    private val BARE = Regex("""^(\d{1,3}(?:\.\d{1,3}){3}|[A-Za-z0-9](?:[A-Za-z0-9.-]*[A-Za-z0-9])?\.[A-Za-z]{2,}):(\d{1,5})$""")

    fun read(text: String, url: String): String {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
        if (lines.isEmpty()) return text
        val found = lines.mapNotNull { line -> BARE.matchEntire(line)?.takeIf { it.groupValues[2].toInt() in 1..65535 } }
        if (found.size * 2 < lines.size) return text
        val scheme = schemeOf(url) ?: return text
        return found.joinToString("\n") { "$scheme://${it.value}#${it.value}" }
    }

    // SOCKS4 is left out on purpose: the engines here speak SOCKS5 and HTTP.
    private fun schemeOf(url: String): String? {
        val path = url.substringAfter("://").substringAfter('/', "").lowercase()
        return when {
            "socks4" in path -> null
            "socks" in path -> "socks"
            "http" in path -> "http"
            else -> null
        }
    }
}
