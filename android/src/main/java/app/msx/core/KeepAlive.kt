package app.msx.core

import android.app.Activity
import android.app.ActivityManager
import android.app.AlertDialog
import android.app.ApplicationExitInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import app.msx.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/**
 * Many phones close apps by themselves to save battery, also a VPN. The app cannot forbid that; only the
 * person can, in the settings of the phone. This asks once after the first connection, and again only when
 * the phone really closed the app while the VPN was wanted.
 */
object KeepAlive {
    private const val STORE = "keep_alive"
    private const val ASKED = "asked"
    private const val KILLED = "killed"
    private const val SEEN = "last_exit"

    // The page where each maker lets an app run in the background.
    private val makers = listOf(
        "com.miui.securitycenter" to "com.miui.permcenter.autostart.AutoStartManagementActivity",
        "com.huawei.systemmanager" to "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
        "com.hihonor.systemmanager" to "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
        "com.coloros.safecenter" to "com.coloros.safecenter.permission.startup.StartupAppListActivity",
        "com.oplus.safecenter" to "com.oplus.safecenter.permission.startup.StartupAppListActivity",
        "com.vivo.permissionmanager" to "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
        "com.samsung.android.lool" to "com.samsung.android.sm.ui.battery.BatteryActivity",
    )

    private fun store(context: Context) = context.getSharedPreferences(STORE, Context.MODE_PRIVATE)

    /** At the start of the app: why did it end last time? The answer goes into the log of the app. */
    fun readLastExit(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        runCatching {
            val last = context.getSystemService(ActivityManager::class.java)
                .getHistoricalProcessExitReasons(context.packageName, 0, 8)
                .firstOrNull { it.processName == context.packageName } ?: return
            if (last.timestamp <= store(context).getLong(SEEN, 0)) return
            val wanted = context.getSharedPreferences("session", Context.MODE_PRIVATE).getBoolean("wanted", false)
            LogBus.append("I/LastExit: reason ${last.reason}, importance ${last.importance}, vpn wanted $wanted, ${last.description.orEmpty().take(80)}")
            val byPhone = last.reason !in setOf(
                ApplicationExitInfo.REASON_EXIT_SELF, ApplicationExitInfo.REASON_CRASH,
                ApplicationExitInfo.REASON_CRASH_NATIVE, ApplicationExitInfo.REASON_PACKAGE_UPDATED,
            )
            store(context).edit().putLong(SEEN, last.timestamp).putBoolean(KILLED, wanted && byPhone).apply()
        }
    }

    suspend fun waitForReason(context: Context) {
        if (!store(context).getBoolean(KILLED, false)) {
            VpnManager.status.first { it.state.isActive && !it.state.isTransitioning }
        }
        delay(2_500)
    }

    fun askIfNeeded(activity: Activity) {
        val store = store(activity)
        val killed = store.getBoolean(KILLED, false)
        val exempt = activity.getSystemService(PowerManager::class.java)
            ?.isIgnoringBatteryOptimizations(activity.packageName) ?: true
        val maker = makerPage(activity)
        if (exempt && (!killed || maker == null)) return
        if (!killed && store.getBoolean(ASKED, false)) return
        store.edit().putBoolean(ASKED, true).putBoolean(KILLED, false).apply()
        AlertDialog.Builder(activity)
            .setTitle(R.string.keep_alive_title)
            .setMessage(if (killed) R.string.keep_alive_killed else R.string.keep_alive_body)
            .setPositiveButton(R.string.keep_alive_allow) { _, _ -> if (exempt && maker != null) open(activity, maker) else battery(activity) }
            .apply { if (!exempt && maker != null) setNeutralButton(R.string.keep_alive_maker) { _, _ -> open(activity, maker) } }
            .setNegativeButton(R.string.keep_alive_later, null)
            .show()
    }

    private fun makerPage(context: Context): Intent? = makers.firstNotNullOfOrNull { (app, page) ->
        Intent().setComponent(ComponentName(app, page)).takeIf { it.resolveActivity(context.packageManager) != null }
    }

    private fun battery(activity: Activity) {
        // The store edition may not ask directly; there the list of the phone opens.
        val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.fromParts("package", activity.packageName, null))
        if (app.msx.BuildConfig.FLAVOR == "play" || !open(activity, direct)) {
            open(activity, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    private fun open(activity: Activity, page: Intent) = runCatching { activity.startActivity(page) }.isSuccess
}
