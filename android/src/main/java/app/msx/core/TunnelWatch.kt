package app.msx.core

import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Binder
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Process

/**
 * A very small second process that lives only while the VPN is on. Android 15 does not start a VPN service
 * again when its process was killed: it loses the link between the two before it handles the death. This
 * process sees the death and binds to the service, and that starts it.
 */
class TunnelWatch : Service() {
    override fun onBind(intent: Intent?): IBinder {
        needed(applicationContext)
        return Binder()
    }

    override fun onDestroy() {
        // Either the user switched the VPN off or its process died. A second later it is clear which.
        lookSoon(applicationContext)
        super.onDestroy()
    }

    companion object {
        const val WAKE = "app.msx.core.WAKE"
        private const val LOOK_AFTER_MS = 1_000L
        private const val GIVE_UP_AFTER = 5

        private val main by lazy { Handler(Looper.getMainLooper()) }
        private var tunnel: IBinder? = null
        private var link: ServiceConnection? = null
        private var tries = 0

        private fun needed(app: Context) {
            main.removeCallbacksAndMessages(null)
            tries = 0
            if (tunnel?.pingBinder() != true) hold(app)
        }

        private fun lookSoon(app: Context) {
            main.removeCallbacksAndMessages(null)
            main.postDelayed({ look(app) }, LOOK_AFTER_MS)
        }

        private fun look(app: Context) {
            if (tunnel?.pingBinder() == true || tries >= GIVE_UP_AFTER) return leave(app)
            tries++
            hold(app)
            main.postDelayed({ if (tunnel?.pingBinder() != true) look(app) }, LOOK_AFTER_MS * 5 * tries)
        }

        private fun hold(app: Context) {
            link?.let { runCatching { app.unbindService(it) } }
            tunnel = null
            val next = object : ServiceConnection {
                override fun onServiceConnected(name: ComponentName?, service: IBinder?) { tunnel = service }
                override fun onServiceDisconnected(name: ComponentName?) { tunnel = null; lookSoon(app) }
                override fun onNullBinding(name: ComponentName?) = leave(app)   // the user does not want it any more
            }
            link = next
            runCatching {
                app.bindService(Intent(app, MsxVpnService::class.java).setAction(WAKE), next, Context.BIND_AUTO_CREATE)
            }
        }

        private fun leave(app: Context) {
            link?.let { runCatching { app.unbindService(it) } }
            link = null
            Process.killProcess(Process.myPid())
        }

        fun isOwnProcess(): Boolean = runCatching {
            java.io.File("/proc/self/cmdline").readText().substringBefore('\u0000').endsWith(":watch")
        }.getOrDefault(false)
    }
}
