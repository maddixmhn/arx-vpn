// The scanner library is compiled for exactly this class name; renaming it breaks loading.
package dev.cluvex.zedsecure.scan

import app.msx.scan.ScanProtector

object ZedScanNative {
    @Volatile
    private var loaded: Boolean? = null

    fun ensure(load: () -> Unit): Boolean {
        loaded?.let { return it }
        synchronized(this) {
            loaded?.let { return it }
            val ok = runCatching {
                load()
                version()
            }.isSuccess
            loaded = ok
            return ok
        }
    }

    @JvmStatic
    external fun start(config: String, protector: ScanProtector?): Long

    @JvmStatic
    external fun poll(handle: Long, waitMs: Int): String?

    @JvmStatic
    external fun stop(handle: Long)

    @JvmStatic
    external fun free(handle: Long)

    @JvmStatic
    external fun countryGroups(geoip: String, codes: String): String?

    @JvmStatic
    external fun version(): String
}
