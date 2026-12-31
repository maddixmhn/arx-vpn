package app.msx.core

import app.msx.domain.config.SshProfile
import app.msx.shared.resources.Res

/** Runs [script] as root on the owner's machine and reports every line it prints. Blocking; call it off the main thread. */
internal expect fun runOnServer(profile: SshProfile, script: String, onLine: (String) -> Unit)

/** Turns a bare Linux machine into the owner's own REALITY server, over the SSH login they already have. */
object ServerSetup {
    enum class Step { Login, check, download, keys, start }

    class Failed(val reason: String) : Exception(reason)

    private val address = Regex("[A-Za-z0-9.:-]{3,253}")

    fun validAddress(host: String): Boolean = address.matches(host)

    suspend fun build(profile: SshProfile, onStep: (Step) -> Unit): String {
        require(validAddress(profile.host))
        val script = Res.readBytes("files/setup/server.sh").decodeToString()
        var link: String? = null
        var failure: String? = null
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            onStep(Step.Login)
            runOnServer(profile, "export ARX_ADDRESS='${profile.host}'\n$script") { line ->
                when {
                    line.startsWith("ARX-VPN-STEP ") -> Step.entries.firstOrNull { it.name == line.substringAfter(' ').trim() }?.let(onStep)
                    line.startsWith("ARX-VPN-FAIL ") -> failure = line.substringAfter(' ').trim()
                    line.startsWith("ARX-VPN-LINK ") -> link = line.substringAfter(' ').trim()
                }
            }
        }
        failure?.let { throw Failed(it) }
        return link ?: throw Failed("root")
    }
}
