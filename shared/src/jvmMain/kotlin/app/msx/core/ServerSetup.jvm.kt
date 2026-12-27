package app.msx.core

import app.msx.domain.config.SshProfile

internal actual fun runOnServer(profile: SshProfile, script: String, onLine: (String) -> Unit) =
    SshController(profile, cipher = "auto", compression = false, listenPort = 0).runAsRoot(script, onLine)
